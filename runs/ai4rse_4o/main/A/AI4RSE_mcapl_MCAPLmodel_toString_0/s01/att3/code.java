public String toString() {
    configureOutputFormat();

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

private void configureOutputFormat() {
    if (config.containsKey("ajpf.target_modelchecker")) {
        String targetModelChecker = config.getProperty("ajpf.target_modelchecker");
        output = switch (targetModelChecker) {
            case "spin" -> OutputFormat.Promela;
            case "prism" -> OutputFormat.Prism;
            default -> OutputFormat.Default;
        };
    }
}

private String generatePrismModel() {
    StringBuilder prismModel = new StringBuilder();
    prismModel.append("dtmc\n\nmodule jpfModel\n");
    prismModel.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");

    higheststatenum = states_by_num.size() - 1;

    if (!props.isEmpty()) {
        appendPrismProperties(prismModel);
    }

    appendTransitions(prismModel, this::appendPrismEdge);

    prismModel.append("endmodule");
    return prismModel.toString();
}

private void appendPrismProperties(StringBuilder prismModel) {
    ModelState init = states_by_num.get(0);
    for (Proposition p : props) {
        String pString = convertPropForSpin(p.toString());
        prismModel.append(pString).append(": bool init ")
                  .append(init.getProps().contains(p) ? "true" : "false").append(";\n");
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
    HashMap<Proposition, String> propStringMap = new HashMap<>();

    if (!props.isEmpty()) {
        appendPromelaProperties(promelaModel, propStringMap);
    }

    promelaModel.append("active proctype JPFModel()\n{\n");
    appendStates(promelaModel, propStringMap, this::appendPromelaStateTransitions);
    promelaModel.append("}");
    return promelaModel.toString();
}

private void appendPromelaProperties(StringBuilder promelaModel, HashMap<Proposition, String> propStringMap) {
    promelaModel.append("bool ");
    int i = 1;
    for (Proposition p : props) {
        String pString = convertPropForSpin(p.toString());
        promelaModel.append(pString);
        if (i < props.size()) {
            promelaModel.append(", ");
        }
        i++;
        propStringMap.put(p, pString);
    }
    promelaModel.append(";\n\n");
}

private void appendPromelaStateTransitions(StringBuilder model, int from, Set<Integer> edges) {
    if (edges.size() > 1) {
        model.append("\tif\n");
        for (int to : edges) {
            model.append("\t:: goto ").append(getStateLabel(to)).append(";\n");
        }
        model.append("\tfi;\n");
    } else {
        for (int to : edges) {
            model.append("\tgoto ").append(getStateLabel(to)).append(";\n");
        }
    }
}

private String generateDefaultModel() {
    StringBuilder defaultModel = new StringBuilder();
    defaultModel.append("MODEL PRODUCED BY AJPF\nModel States:\n=============\n\n");

    appendStates(defaultModel, null, this::appendDefaultStateTransitions);

    defaultModel.append("\nModel Edges:\n=============\n\n");
    appendTransitions(defaultModel, this::appendDefaultEdge);

    return defaultModel.toString();
}

private void appendDefaultStateTransitions(StringBuilder model, int from, Set<Integer> edges) {
    for (int to : edges) {
        model.append(printEdge(from, to, output));
    }
}

private void appendTransitions(StringBuilder model, BiConsumer<StringBuilder, Integer, Integer> edgeAppender) {
    for (ModelState state : states_by_num.values()) {
        int from = state.getNum();
        Set<Integer> edges = model_edges.get(from);
        if (edges != null) {
            model.append("[] state = ").append(from).append(" -> ");
            boolean firstEdge = true;
            for (int to : edges) {
                if (!firstEdge) {
                    model.append(" + ");
                }
                firstEdge = false;
                edgeAppender.accept(model, from, to);
            }
            model.append(";\n");
        }
    }
}

private void appendStates(StringBuilder model, HashMap<Proposition, String> propStringMap,
                          BiConsumer<StringBuilder, Integer, Set<Integer>> stateTransitionAppender) {
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        model.append(getStateLabel(num)).append(":\n");
        appendStateProperties(model, state, propStringMap);
        Set<Integer> edges = model_edges.get(num);
        if (edges != null) {
            stateTransitionAppender.accept(model, num, edges);
        } else {
            model.append("\tprintf(\"end state\\n\");\n");
        }
    }
}

private void appendStateProperties(StringBuilder model, ModelState state, HashMap<Proposition, String> propStringMap) {
    for (Proposition p : props) {
        String pString = propStringMap != null ? propStringMap.get(p) : p.toString();
        model.append("\t").append(pString).append(" = ")
             .append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    }
}

private String getStateLabel(int num) {
    return num < 0 ? "end_state" + Math.abs(num) : "state" + num;
}

private void appendDefaultEdge(StringBuilder model, int from, int to) {
    model.append(printEdge(from, to, output));
}