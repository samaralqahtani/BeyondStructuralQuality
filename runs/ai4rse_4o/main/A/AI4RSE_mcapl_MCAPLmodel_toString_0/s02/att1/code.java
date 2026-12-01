public String toString() {
    configureOutputFormat();

    switch (output) {
        case Prism:
            return generatePrismModel();
        case Promela:
            return generatePromelaModel();
        default:
            return generateDefaultModel();
    }
}

private void configureOutputFormat() {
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
    StringBuilder sb = new StringBuilder();
    sb.append("dtmc\n\nmodule jpfModel\n");
    sb.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");

    higheststatenum = states_by_num.size() - 1;

    appendPrismProperties(sb);
    appendPrismTransitions(sb);

    sb.append("endmodule");
    return sb.toString();
}

private void appendPrismProperties(StringBuilder sb) {
    if (!props.isEmpty()) {
        ModelState init = states_by_num.get(0);
        for (Proposition p : props) {
            String pstring = convertPropForSpin(p.toString());
            sb.append(pstring).append(": bool init ")
              .append(init.getProps().contains(p) ? "true" : "false").append(";\n");
        }
    }
}

private void appendPrismTransitions(StringBuilder sb) {
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        Set<Integer> edges = model_edges.get(num);
        if (edges != null) {
            sb.append("[] state = ").append(num).append(" -> ");
            appendPrismEdges(sb, num, edges);
            sb.append(";\n");
        }
    }
}

private void appendPrismEdges(StringBuilder sb, int from, Set<Integer> edges) {
    boolean initialEdge = true;
    for (int to : edges) {
        if (!initialEdge) {
            sb.append(" + ");
        } else {
            initialEdge = false;
        }
        sb.append(printEdge(from, to, output));
        appendPrismEdgeProperties(sb, to);
    }
}

private void appendPrismEdgeProperties(StringBuilder sb, int to) {
    for (Proposition p : props) {
        ModelState toState = states_by_num.get(to);
        String pstring = convertPropForSpin(p.toString());
        sb.append(" & (").append(pstring).append("'= ")
          .append(toState.getProps().contains(p) ? "true" : "false").append(")");
    }
}

private String generatePromelaModel() {
    StringBuilder sb = new StringBuilder();
    HashMap<Proposition, String> propStringMap = new HashMap<>();

    appendPromelaProperties(sb, propStringMap);
    appendPromelaStates(sb, propStringMap);

    return sb.toString();
}

private void appendPromelaProperties(StringBuilder sb, HashMap<Proposition, String> propStringMap) {
    if (!props.isEmpty()) {
        sb.append("bool ");
        int i = 1;
        for (Proposition p : props) {
            String pstring = convertPropForSpin(p.toString());
            sb.append(pstring);
            if (i < props.size()) {
                sb.append(", ");
                i++;
            }
            propStringMap.put(p, pstring);
        }
        sb.append("\n\n");
    }
}

private void appendPromelaStates(StringBuilder sb, HashMap<Proposition, String> propStringMap) {
    sb.append("active proctype JPFModel()\n{\n");
    for (ModelState state : states_by_num.values()) {
        appendPromelaState(sb, state, propStringMap);
    }
    sb.append("}");
}

private void appendPromelaState(StringBuilder sb, ModelState state, HashMap<Proposition, String> propStringMap) {
    int num = state.getNum();
    sb.append(num < 0 ? "end_state" + Math.abs(num) : "state" + num).append(":\n");

    appendPromelaStateProperties(sb, state, propStringMap);
    appendPromelaStateTransitions(sb, num);
}

private void appendPromelaStateProperties(StringBuilder sb, ModelState state, HashMap<Proposition, String> propStringMap) {
    for (Proposition p : props) {
        String pstring = propStringMap.get(p);
        sb.append("\t").append(pstring).append(" = ")
          .append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    }
}

private void appendPromelaStateTransitions(StringBuilder sb, int num) {
    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        if (edges.size() > 1) {
            sb.append("\tif\n");
            for (int to : edges) {
                sb.append("\t:: goto ").append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n");
            }
            sb.append("\tfi;\n");
        } else {
            for (int to : edges) {
                sb.append("\tgoto ").append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n");
            }
        }
    } else {
        sb.append("\tprintf(\"end state\\n\");\n");
    }
}

private String generateDefaultModel() {
    StringBuilder sb = new StringBuilder();
    sb.append("MODEL PRODUCED BY AJPF\n")
      .append("Model States:\n=============\n\n");

    appendDefaultStates(sb);
    appendDefaultEdges(sb);

    return sb.toString();
}

private void appendDefaultStates(StringBuilder sb) {
    for (ModelState state : states_by_num.values()) {
        sb.append(state.toVerboseString()).append("\n");
        for (Proposition p : props) {
            sb.append("\t").append(p.toString()).append(" = ")
              .append(state.getProps().contains(p) ? "true" : "false").append(";\n");
        }
    }
}

private void appendDefaultEdges(StringBuilder sb) {
    sb.append("\nModel Edges:\n=============\n\n");
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            sb.append(printEdge(from, to, output));
        }
    }
}