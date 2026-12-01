public String toString() {
    setOutputFormatBasedOnConfig();

    StringBuilder sb = new StringBuilder();
    switch (output) {
        case Prism:
            sb.append(generatePrismModel());
            break;
        case Promela:
            sb.append(generatePromelaModel());
            break;
        case Default:
            sb.append(generateDefaultModel());
            break;
    }
    return sb.toString();
}

private void setOutputFormatBasedOnConfig() {
    if (config.containsKey("ajpf.target_modelchecker")) {
        String targetChecker = config.getProperty("ajpf.target_modelchecker");
        output = "spin".equals(targetChecker) ? OutputFormat.Promela : "prism".equals(targetChecker) ? OutputFormat.Prism : OutputFormat.Default;
    }
}

private String generatePrismModel() {
    StringBuilder sb = new StringBuilder();
    sb.append("dtmc\n\nmodule jpfModel\n");
    sb.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");

    higheststatenum = states_by_num.size() - 1;

    if (!props.isEmpty()) {
        appendPrismProperties(sb);
    }

    states_by_num.values().forEach(state -> appendPrismStateTransitions(sb, state));

    sb.append("endmodule");
    return sb.toString();
}

private void appendPrismProperties(StringBuilder sb) {
    ModelState init = states_by_num.get(0);
    props.forEach(p -> {
        String pstring = convertPropForSpin(p.toString());
        sb.append(pstring).append(": bool init ").append(init.getProps().contains(p) ? "true" : "false").append(";\n");
    });
}

private void appendPrismStateTransitions(StringBuilder sb, ModelState state) {
    int num = state.getNum();
    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        sb.append("[] state = ").append(num).append(" -> ");
        sb.append(edges.stream()
                .map(to -> buildPrismEdge(num, to))
                .reduce((a, b) -> a + " + " + b)
                .orElse(""));
        sb.append(";\n");
    }
}

private String buildPrismEdge(int from, int to) {
    StringBuilder sb = new StringBuilder(printEdge(from, to, output));
    ModelState toState = states_by_num.get(to);
    props.forEach(p -> {
        String pstring = convertPropForSpin(p.toString());
        sb.append(" & (").append(pstring).append("'= ").append(toState.getProps().contains(p) ? "true" : "false").append(")");
    });
    return sb.toString();
}

private String generatePromelaModel() {
    StringBuilder sb = new StringBuilder();
    Map<Proposition, String> propStringMap = new HashMap<>();

    if (!props.isEmpty()) {
        appendPromelaPropertyDeclarations(sb, propStringMap);
    }

    sb.append("active proctype JPFModel()\n{\n");
    states_by_num.values().forEach(state -> appendPromelaState(sb, state, propStringMap));
    sb.append("}");
    return sb.toString();
}

private void appendPromelaPropertyDeclarations(StringBuilder sb, Map<Proposition, String> propStringMap) {
    sb.append("bool ");
    int[] counter = {1};
    props.forEach(p -> {
        String pstring = convertPropForSpin(p.toString());
        sb.append(pstring);
        if (counter[0] < props.size()) sb.append(", ");
        counter[0]++;
        propStringMap.put(p, pstring);
    });
    sb.append("\n\n");
}

private void appendPromelaState(StringBuilder sb, ModelState state, Map<Proposition, String> propStringMap) {
    int num = state.getNum();
    sb.append(num < 0 ? "end_state" + Math.abs(num) : "state" + num).append(":\n");

    props.forEach(p -> {
        String pstring = propStringMap.get(p);
        sb.append("\t").append(pstring).append(" = ").append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    });

    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        appendPromelaEdges(sb, edges);
    } else {
        sb.append("\tprintf(\"end state\\n\");\n");
    }
}

private void appendPromelaEdges(StringBuilder sb, Set<Integer> edges) {
    if (edges.size() > 1) {
        sb.append("\tif\n");
        edges.forEach(to -> sb.append("\t:: goto ").append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n"));
        sb.append("\tfi;\n");
    } else {
        edges.forEach(to -> sb.append("\tgoto ").append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n"));
    }
}

private String generateDefaultModel() {
    StringBuilder sb = new StringBuilder();
    sb.append("MODEL PRODUCED BY AJPF\nModel States:\n=============\n\n");

    states_by_num.values().forEach(state -> {
        sb.append(state.toVerboseString()).append("\n");
        appendDefaultStateProperties(sb, state);
    });

    sb.append("\nModel Edges:\n=============\n\n");
    model_edges.forEach((from, toSet) -> toSet.forEach(to -> sb.append(printEdge(from, to, output))));
    return sb.toString();
}

private void appendDefaultStateProperties(StringBuilder sb, ModelState state) {
    props.forEach(p -> sb.append("\t").append(p.toString()).append(" = ").append(state.getProps().contains(p) ? "true" : "false").append(";\n"));
}