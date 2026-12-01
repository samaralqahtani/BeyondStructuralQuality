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
        output = "spin".equals(targetModelChecker) ? OutputFormat.Promela : OutputFormat.Prism;
    }
}

private String generatePrismModel() {
    StringBuilder prismModel = new StringBuilder("dtmc\n\nmodule jpfModel\n");
    prismModel.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");

    higheststatenum = states_by_num.size() - 1;
    appendPrismProperties(prismModel, states_by_num.get(0));
    states_by_num.values().forEach(state -> appendPrismStateTransitions(prismModel, state));

    prismModel.append("endmodule");
    return prismModel.toString();
}

private void appendPrismProperties(StringBuilder prismModel, ModelState init) {
    props.forEach(p -> {
        String propString = convertPropForSpin(p.toString());
        prismModel.append(propString).append(": bool init ")
                  .append(init.getProps().contains(p) ? "true" : "false").append(";\n");
    });
}

private void appendPrismStateTransitions(StringBuilder prismModel, ModelState state) {
    int num = state.getNum();
    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        prismModel.append("[] state = ").append(num).append(" -> ");
        appendEdgesWithProperties(prismModel, edges, num);
        prismModel.append(";\n");
    }
}

private void appendEdgesWithProperties(StringBuilder model, Set<Integer> edges, int from) {
    boolean initialEdge = true;
    for (int to : edges) {
        if (!initialEdge) model.append(" + ");
        initialEdge = false;
        model.append(printEdge(from, to, output));
        appendEdgeProperties(model, to);
    }
}

private void appendEdgeProperties(StringBuilder model, int to) {
    ModelState toState = states_by_num.get(to);
    props.forEach(p -> {
        String propString = convertPropForSpin(p.toString());
        model.append(" & (").append(propString).append("'= ")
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
            String propString = convertPropForSpin(p.toString());
            promelaModel.append(propString);
            if (i < props.size()) promelaModel.append(", ");
            i++;
            propStringMap.put(p, propString);
        }
        promelaModel.append(";\n\n");
    }
    return propStringMap;
}

private void appendPromelaState(StringBuilder promelaModel, ModelState state, Map<Proposition, String> propStringMap) {
    int num = state.getNum();
    promelaModel.append(num < 0 ? "end_state" + Math.abs(num) : "state" + num).append(":\n");

    props.forEach(p -> {
        String propString = propStringMap.get(p);
        promelaModel.append("\t").append(propString).append(" = ")
                    .append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    });

    Set<Integer> edges = model_edges.get(num);
    if (edges != null) appendPromelaTransitions(promelaModel, edges);
    else promelaModel.append("\tprintf(\"end state\\n\");\n");
}

private void appendPromelaTransitions(StringBuilder promelaModel, Set<Integer> edges) {
    if (edges.size() > 1) {
        promelaModel.append("\tif\n");
        edges.forEach(to -> promelaModel.append("\t:: goto ").append(getStateLabel(to)).append(";\n"));
        promelaModel.append("\tfi;\n");
    } else {
        edges.forEach(to -> promelaModel.append("\tgoto ").append(getStateLabel(to)).append(";\n"));
    }
}

private String getStateLabel(int stateNum) {
    return stateNum < 0 ? "end_state" + Math.abs(stateNum) : "state" + stateNum;
}

private String generateDefaultModel() {
    StringBuilder defaultModel = new StringBuilder("MODEL PRODUCED BY AJPF\nModel States:\n=============\n\n");
    states_by_num.values().forEach(state -> {
        defaultModel.append(state.toVerboseString()).append("\n");
        appendDefaultProperties(defaultModel, state);
    });

    defaultModel.append("\nModel Edges:\n=============\n\n");
    model_edges.forEach((from, toSet) -> toSet.forEach(to -> defaultModel.append(printEdge(from, to, output))));
    return defaultModel.toString();
}

private void appendDefaultProperties(StringBuilder defaultModel, ModelState state) {
    props.forEach(p -> defaultModel.append("\t").append(p.toString()).append(" = ")
                                   .append(state.getProps().contains(p) ? "true" : "false").append(";\n"));
}