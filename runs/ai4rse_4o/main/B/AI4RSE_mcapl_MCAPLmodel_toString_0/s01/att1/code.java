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
        if ("spin".equals(targetModelChecker)) {
            output = OutputFormat.Promela;
        } else if ("prism".equals(targetModelChecker)) {
            output = OutputFormat.Prism;
        }
    }
}

private String generatePrismModel() {
    StringBuilder prismModel = new StringBuilder("dtmc\n\nmodule jpfModel\n");
    prismModel.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    higheststatenum = states_by_num.size() - 1;

    appendPrismProperties(prismModel);
    appendPrismTransitions(prismModel);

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

private void appendPrismTransitions(StringBuilder prismModel) {
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        Set<Integer> edges = model_edges.get(num);
        if (edges != null) {
            prismModel.append("[] state = ").append(num).append(" -> ");
            appendPrismEdges(prismModel, num, edges);
            prismModel.append(";\n");
        }
    }
}

private void appendPrismEdges(StringBuilder prismModel, int from, Set<Integer> edges) {
    boolean isFirstEdge = true;
    for (int to : edges) {
        if (!isFirstEdge) {
            prismModel.append(" + ");
        } else {
            isFirstEdge = false;
        }
        prismModel.append(printEdge(from, to, output));
        appendPrismEdgeProperties(prismModel, to);
    }
}

private void appendPrismEdgeProperties(StringBuilder prismModel, int to) {
    ModelState toState = states_by_num.get(to);
    for (Proposition p : props) {
        String pString = convertPropForSpin(p.toString());
        prismModel.append(" & (").append(pString).append("'= ")
                  .append(toState.getProps().contains(p) ? "true" : "false").append(")");
    }
}

private String generatePromelaModel() {
    StringBuilder promelaModel = new StringBuilder();
    Map<Proposition, String> propStringMap = appendPromelaProperties(promelaModel);

    promelaModel.append("active proctype JPFModel()\n{\n");
    appendPromelaStates(promelaModel, propStringMap);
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

private void appendPromelaStates(StringBuilder promelaModel, Map<Proposition, String> propStringMap) {
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        promelaModel.append(num < 0 ? "end_state" + Math.abs(num) : "state" + num).append(":\n");
        appendPromelaStateProperties(promelaModel, state, propStringMap);
        appendPromelaStateTransitions(promelaModel, num);
    }
}

private void appendPromelaStateProperties(StringBuilder promelaModel, ModelState state, Map<Proposition, String> propStringMap) {
    for (Proposition p : props) {
        String pString = propStringMap.get(p);
        promelaModel.append("\t").append(pString).append(" = ")
                    .append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    }
}

private void appendPromelaStateTransitions(StringBuilder promelaModel, int num) {
    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        if (edges.size() > 1) {
            promelaModel.append("\tif\n");
            for (int to : edges) {
                promelaModel.append("\t:: goto ").append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n");
            }
            promelaModel.append("\tfi;\n");
        } else {
            for (int to : edges) {
                promelaModel.append("\tgoto ").append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n");
            }
        }
    } else {
        promelaModel.append("\tprintf(\"end state\\n\");\n");
    }
}

private String generateDefaultModel() {
    StringBuilder defaultModel = new StringBuilder("MODEL PRODUCED BY AJPF\nModel States:\n=============\n\n");
    appendDefaultStates(defaultModel);
    defaultModel.append("\nModel Edges:\n=============\n\n");
    appendDefaultEdges(defaultModel);
    return defaultModel.toString();
}

private void appendDefaultStates(StringBuilder defaultModel) {
    for (ModelState state : states_by_num.values()) {
        defaultModel.append(state.toVerboseString()).append("\n");
        for (Proposition p : props) {
            defaultModel.append("\t").append(p.toString()).append(" = ")
                        .append(state.getProps().contains(p) ? "true" : "false").append(";\n");
        }
    }
}

private void appendDefaultEdges(StringBuilder defaultModel) {
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            defaultModel.append(printEdge(from, to, output));
        }
    }
}