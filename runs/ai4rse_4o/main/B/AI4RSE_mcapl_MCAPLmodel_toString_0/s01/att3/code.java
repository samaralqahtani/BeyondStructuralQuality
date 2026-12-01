public String toString() {
    setOutputFormatBasedOnConfig();

    StringBuilder result = new StringBuilder();
    switch (output) {
        case Prism:
            result.append(generatePrismModel());
            break;
        case Promela:
            result.append(generatePromelaModel());
            break;
        case Default:
            result.append(generateDefaultModel());
            break;
    }
    return result.toString();
}

private void setOutputFormatBasedOnConfig() {
    if (config.containsKey("ajpf.target_modelchecker")) {
        String targetModelChecker = config.getProperty("ajpf.target_modelchecker");
        output = "spin".equals(targetModelChecker) ? OutputFormat.Promela : 
                 "prism".equals(targetModelChecker) ? OutputFormat.Prism : 
                 OutputFormat.Default;
    }
}

private String generatePrismModel() {
    StringBuilder prismModel = new StringBuilder("dtmc\n\nmodule jpfModel\n");
    prismModel.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    higheststatenum = states_by_num.size() - 1;

    appendPrismProperties(prismModel);
    appendTransitions(prismModel, this::appendPrismEdge);

    prismModel.append("endmodule");
    return prismModel.toString();
}

private void appendPrismProperties(StringBuilder prismModel) {
    if (!props.isEmpty()) {
        ModelState init = states_by_num.get(0);
        for (Proposition p : props) {
            String pString = convertPropForSpin(p.toString());
            prismModel.append(pString).append(": bool init ")
                      .append(init.getProps().contains(p) ? "true" : "false").append(";\n");
        }
    }
}

private void appendPrismEdge(StringBuilder model, int from, int to) {
    model.append(printEdge(from, to, output));
    ModelState toState = states_by_num.get(to);
    for (Proposition p : props) {
        String pString = convertPropForSpin(p.toString());
        model.append(" & (").append(pString).append("'= ")
             .append(toState.getProps().contains(p) ? "true" : "false").append(")");
    }
}

private String generatePromelaModel() {
    StringBuilder promelaModel = new StringBuilder();
    Map<Proposition, String> propStringMap = appendPromelaProperties(promelaModel);

    promelaModel.append("active proctype JPFModel()\n{\n");
    appendStates(promelaModel, propStringMap, this::appendPromelaStateTransitions);
    promelaModel.append("}");
    return promelaModel.toString();
}

private Map<Proposition, String> appendPromelaProperties(StringBuilder promelaModel) {
    Map<Proposition, String> propStringMap = new HashMap<>();
    if (!props.isEmpty()) {
        promelaModel.append("bool ");
        int i = 1;
        for (Proposition p : props) {
            String pString = convertPropForSpin(p.toString());
            promelaModel.append(pString);
            if (i < props.size()) {
                promelaModel.append(", ");
            }
            propStringMap.put(p, pString);
            i++;
        }
        promelaModel.append("\n\n");
    }
    return propStringMap;
}

private void appendPromelaStateTransitions(StringBuilder model, int num, Set<Integer> edges) {
    if (edges != null) {
        if (edges.size() > 1) {
            model.append("\tif\n");
            for (int to : edges) {
                model.append("\t:: goto ").append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n");
            }
            model.append("\tfi;\n");
        } else {
            for (int to : edges) {
                model.append("\tgoto ").append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n");
            }
        }
    } else {
        model.append("\tprintf(\"end state\\n\");\n");
    }
}

private String generateDefaultModel() {
    StringBuilder defaultModel = new StringBuilder("MODEL PRODUCED BY AJPF\nModel States:\n=============\n\n");
    appendStates(defaultModel, null, this::appendDefaultStateTransitions);
    defaultModel.append("\nModel Edges:\n=============\n\n");
    appendTransitions(defaultModel, this::appendDefaultEdge);
    return defaultModel.toString();
}

private void appendDefaultStateTransitions(StringBuilder model, int num, Set<Integer> edges) {
    // Default model does not require specific transitions for states.
}

private void appendDefaultEdge(StringBuilder model, int from, int to) {
    model.append(printEdge(from, to, output));
}

private void appendStates(StringBuilder model, Map<Proposition, String> propStringMap, StateTransitionAppender transitionAppender) {
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        model.append(num < 0 ? "end_state" + Math.abs(num) : "state" + num).append(":\n");
        appendStateProperties(model, state, propStringMap);
        transitionAppender.appendTransitions(model, num, model_edges.get(num));
    }
}

private void appendStateProperties(StringBuilder model, ModelState state, Map<Proposition, String> propStringMap) {
    for (Proposition p : props) {
        String pString = propStringMap != null ? propStringMap.get(p) : p.toString();
        model.append("\t").append(pString).append(" = ")
             .append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    }
}

private void appendTransitions(StringBuilder model, EdgeAppender edgeAppender) {
    for (int from : model_edges.keySet()) {
        Set<Integer> edges = model_edges.get(from);
        if (edges != null) {
            model.append("[] state = ").append(from).append(" -> ");
            boolean isFirstEdge = true;
            for (int to : edges) {
                if (!isFirstEdge) {
                    model.append(" + ");
                } else {
                    isFirstEdge = false;
                }
                edgeAppender.appendEdge(model, from, to);
            }
            model.append(";\n");
        }
    }
}

@FunctionalInterface
private interface EdgeAppender {
    void appendEdge(StringBuilder model, int from, int to);
}

@FunctionalInterface
private interface StateTransitionAppender {
    void appendTransitions(StringBuilder model, int num, Set<Integer> edges);
}