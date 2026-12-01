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
        output = "spin".equals(targetChecker) ? OutputFormat.Promela : 
                 "prism".equals(targetChecker) ? OutputFormat.Prism : OutputFormat.Default;
    }
}

private String generatePrismModel() {
    StringBuilder prismModel = new StringBuilder("dtmc\n\nmodule jpfModel\n");
    prismModel.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");

    higheststatenum = states_by_num.size() - 1;

    if (!props.isEmpty()) {
        appendPrismProperties(prismModel);
    }

    states_by_num.values().forEach(state -> appendPrismStateTransitions(prismModel, state));

    prismModel.append("endmodule");
    return prismModel.toString();
}

private void appendPrismProperties(StringBuilder prismModel) {
    ModelState init = states_by_num.get(0);
    props.forEach(p -> {
        String pstring = convertPropForSpin(p.toString());
        prismModel.append(pstring).append(": bool init ")
                  .append(init.getProps().contains(p) ? "true" : "false").append(";\n");
    });
}

private void appendPrismStateTransitions(StringBuilder prismModel, ModelState state) {
    int num = state.getNum();
    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        prismModel.append("[] state = ").append(num).append(" -> ");
        appendPrismEdges(prismModel, edges, num);
        prismModel.append(";\n");
    }
}

private void appendPrismEdges(StringBuilder prismModel, Set<Integer> edges, int from) {
    boolean initialEdge = true;
    for (int to : edges) {
        if (!initialEdge) {
            prismModel.append(" + ");
        } else {
            initialEdge = false;
        }
        prismModel.append(printEdge(from, to, output));
        appendPrismEdgeProperties(prismModel, to);
    }
}

private void appendPrismEdgeProperties(StringBuilder prismModel, int to) {
    ModelState toState = states_by_num.get(to);
    props.forEach(p -> {
        String pstring = convertPropForSpin(p.toString());
        prismModel.append(" & (").append(pstring).append("'= ")
                  .append(toState.getProps().contains(p) ? "true" : "false").append(")");
    });
}

private String generatePromelaModel() {
    StringBuilder promelaModel = new StringBuilder();
    Map<Proposition, String> propStringMap = generatePromelaProperties(promelaModel);

    promelaModel.append("active proctype JPFModel()\n{\n");
    states_by_num.values().forEach(state -> appendPromelaState(promelaModel, state, propStringMap));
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
            }
            i++;
            propStringMap.put(p, pstring);
        }
        promelaModel.append(";\n\n");
    }
    return propStringMap;
}

private void appendPromelaState(StringBuilder promelaModel, ModelState state, Map<Proposition, String> propStringMap) {
    int num = state.getNum();
    promelaModel.append(num < 0 ? "end_state" + Math.abs(num) : "state" + num).append(":\n");

    props.forEach(p -> {
        String pstring = propStringMap.get(p);
        promelaModel.append("\t").append(pstring).append(" = ")
                    .append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    });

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
        edges.forEach(to -> promelaModel.append("\t:: goto ")
                                        .append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n"));
        promelaModel.append("\tfi;\n");
    } else {
        edges.forEach(to -> promelaModel.append("\tgoto ")
                                        .append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n"));
    }
}

private String generateDefaultModel() {
    StringBuilder defaultModel = new StringBuilder("MODEL PRODUCED BY AJPF\nModel States:\n=============\n\n");

    states_by_num.values().forEach(state -> {
        defaultModel.append(state.toVerboseString()).append("\n");
        appendDefaultStateProperties(defaultModel, state);
    });

    defaultModel.append("\nModel Edges:\n=============\n\n");
    model_edges.forEach((from, toSet) -> toSet.forEach(to -> defaultModel.append(printEdge(from, to, output))));
    return defaultModel.toString();
}

private void appendDefaultStateProperties(StringBuilder defaultModel, ModelState state) {
    props.forEach(p -> {
        String pstring = p.toString();
        defaultModel.append("\t").append(pstring).append(" = ")
                    .append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    });
}