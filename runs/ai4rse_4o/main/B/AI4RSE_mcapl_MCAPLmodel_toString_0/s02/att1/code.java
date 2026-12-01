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
        if ("spin".equals(targetChecker)) {
            output = OutputFormat.Promela;
        } else if ("prism".equals(targetChecker)) {
            output = OutputFormat.Prism;
        }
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

    for (ModelState state : states_by_num.values()) {
        appendPrismStateTransitions(sb, state);
    }

    sb.append("endmodule");
    return sb.toString();
}

private void appendPrismProperties(StringBuilder sb) {
    ModelState init = states_by_num.get(0);
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        sb.append(pstring).append(": bool init ").append(init.getProps().contains(p) ? "true" : "false").append(";\n");
    }
}

private void appendPrismStateTransitions(StringBuilder sb, ModelState state) {
    int num = state.getNum();
    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        sb.append("[] state = ").append(num).append(" -> ");
        boolean initialEdge = true;
        for (int to : edges) {
            if (!initialEdge) {
                sb.append(" + ");
            } else {
                initialEdge = false;
            }
            sb.append(printEdge(num, to, output));
            appendPrismEdgeProperties(sb, to);
        }
        sb.append(";\n");
    }
}

private void appendPrismEdgeProperties(StringBuilder sb, int to) {
    ModelState toState = states_by_num.get(to);
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        sb.append(" & (").append(pstring).append("'= ").append(toState.getProps().contains(p) ? "true" : "false").append(")");
    }
}

private String generatePromelaModel() {
    StringBuilder sb = new StringBuilder();
    HashMap<Proposition, String> propStringHash = new HashMap<>();

    if (!props.isEmpty()) {
        appendPromelaPropertyDeclarations(sb, propStringHash);
    }

    sb.append("active proctype JPFModel()\n{\n");
    for (ModelState state : states_by_num.values()) {
        appendPromelaState(sb, state, propStringHash);
    }
    sb.append("}");
    return sb.toString();
}

private void appendPromelaPropertyDeclarations(StringBuilder sb, HashMap<Proposition, String> propStringHash) {
    sb.append("bool ");
    int i = 1;
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        sb.append(pstring);
        if (i < props.size()) {
            sb.append(", ");
        }
        i++;
        propStringHash.put(p, pstring);
    }
    sb.append("\n\n");
}

private void appendPromelaState(StringBuilder sb, ModelState state, HashMap<Proposition, String> propStringHash) {
    int num = state.getNum();
    sb.append(num < 0 ? "end_state" + Math.abs(num) : "state" + num).append(":\n");

    for (Proposition p : props) {
        String pstring = propStringHash.get(p);
        sb.append("\t").append(pstring).append(" = ").append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    }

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
        for (int to : edges) {
            sb.append("\t:: goto ").append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n");
        }
        sb.append("\tfi;\n");
    } else {
        for (int to : edges) {
            sb.append("\tgoto ").append(to < 0 ? "end_state" + Math.abs(to) : "state" + to).append(";\n");
        }
    }
}

private String generateDefaultModel() {
    StringBuilder sb = new StringBuilder();
    sb.append("MODEL PRODUCED BY AJPF\nModel States:\n=============\n\n");

    for (ModelState state : states_by_num.values()) {
        sb.append(state.toVerboseString()).append("\n");
        appendDefaultStateProperties(sb, state);
    }

    sb.append("\nModel Edges:\n=============\n\n");
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            sb.append(printEdge(from, to, output));
        }
    }
    return sb.toString();
}

private void appendDefaultStateProperties(StringBuilder sb, ModelState state) {
    for (Proposition p : props) {
        String pstring = p.toString();
        sb.append("\t").append(pstring).append(" = ").append(state.getProps().contains(p) ? "true" : "false").append(";\n");
    }
}