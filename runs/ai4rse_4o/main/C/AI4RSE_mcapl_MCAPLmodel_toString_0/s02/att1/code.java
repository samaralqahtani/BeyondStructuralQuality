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
        String targetChecker = config.getProperty("ajpf.target_modelchecker");
        if ("spin".equals(targetChecker)) {
            output = OutputFormat.Promela;
        } else if ("prism".equals(targetChecker)) {
            output = OutputFormat.Prism;
        }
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

    for (ModelState state : states_by_num.values()) {
        appendPrismStateTransitions(prismModel, state);
    }

    prismModel.append("endmodule");
    return prismModel.toString();
}

private void appendPrismProperties(StringBuilder prismModel) {
    ModelState init = states_by_num.get(0);
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        prismModel.append(pstring).append(": bool init ")
                .append(init.getProps().contains(p) ? "true" : "false").append(";\n");
    }
}

private void appendPrismStateTransitions(StringBuilder prismModel, ModelState state) {
    int num = state.getNum();
    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        prismModel.append("[] state = ").append(num).append(" -> ");
        boolean initialEdge = true;
        for (int to : edges) {
            if (!initialEdge) {
                prismModel.append(" + ");
            } else {
                initialEdge = false;
            }
            prismModel.append(printEdge(num, to, output));
            appendPrismEdgeProperties(prismModel, to);
        }
        prismModel.append(";\n");
    }
}

private void appendPrismEdgeProperties(StringBuilder prismModel, int to) {
    ModelState toState = states_by_num.get(to);
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        prismModel.append(" & (").append(pstring).append("'= ")
                .append(toState.getProps().contains(p) ? "true" : "false").append(")");
    }
}

private String generatePromelaModel() {
    StringBuilder promelaModel = new StringBuilder();
    Map<Proposition, String> propStringMap = generatePromelaProperties(promelaModel);

    promelaModel.append("active proctype JPFModel()\n{\n");
    for (ModelState state : states_by_num.values()) {
        appendPromelaState(promelaModel, state, propStringMap);
    }
    promelaModel.append("}");
    return promelaModel.toString();
}

private Map<Proposition, String> generatePromelaProperties(StringBuilder promelaModel) {
    Map<Proposition, String> propStringMap = new HashMap<>();
    if (!props.isEmpty()) {
        promelaModel.append("bool ");
        int i = 1;
        for (Proposition p : props) {
            String pstring = convertPropForSpin(p.toString());
            promelaModel.append(pstring);
            if (i < props.size()) {
                promelaModel.append(", ");
                i++;
            }
            propStringMap.put(p, pstring);
        }
        promelaModel.append("\n\n");
    }
    return propStringMap;
}

private void appendPromelaState(StringBuilder promelaModel, ModelState state, Map<Proposition, String> propStringMap) {
    int num = state.getNum();
    promelaModel.append(num < 0 ? "end_state" + Math.abs(num) : "state" + num).append(":\n");

    for (Proposition p : props) {
        String pstring = propStringMap.get(p);
        promelaModel.append("\t").append(pstring).append(" = ")
                .append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    }

    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        appendPromelaEdges(promelaModel, edges);
    } else {
        promelaModel.append("\tprintf(\"end state\\n\");\n");
    }
}

private void appendPromelaEdges(StringBuilder promelaModel, Set<Integer> edges) {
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
}

private String generateDefaultModel() {
    StringBuilder defaultModel = new StringBuilder();
    defaultModel.append("MODEL PRODUCED BY AJPF\nModel States:\n=============\n\n");

    for (ModelState state : states_by_num.values()) {
        defaultModel.append(state.toVerboseString()).append("\n");
        appendDefaultStateProperties(defaultModel, state);
    }

    defaultModel.append("\nModel Edges:\n=============\n\n");
    for (Map.Entry<Integer, Set<Integer>> entry : model_edges.entrySet()) {
        int from = entry.getKey();
        for (int to : entry.getValue()) {
            defaultModel.append(printEdge(from, to, output));
        }
    }
    return defaultModel.toString();
}

private void appendDefaultStateProperties(StringBuilder defaultModel, ModelState state) {
    for (Proposition p : props) {
        String pstring = p.toString();
        defaultModel.append("\t").append(pstring).append(" = ")
                .append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    }
}