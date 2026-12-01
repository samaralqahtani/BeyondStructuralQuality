public String toString() {
    updateOutputFormatFromConfig();
    return generateModelString();
}

private void updateOutputFormatFromConfig() {
    if (config.containsKey("ajpf.target_modelchecker")) {
        String target = config.getProperty("ajpf.target_modelchecker");
        if ("spin".equals(target)) {
            output = OutputFormat.Promela;
        } else if ("prism".equals(target)) {
            output = OutputFormat.Prism;
        }
    }
}

private String generateModelString() {
    switch (output) {
        case Prism:    
            return generatePrismModel();
        case Promela:
            return generatePromelaModel();
        case Default:
            return generateDefaultModel();
        default:
            return "";
    }
}

private String generatePrismModel() {
    StringBuilder sb = new StringBuilder();
    appendPrismHeader(sb);
    appendPrismStateDeclarations(sb);
    appendPrismEdges(sb);
    sb.append("endmodule");
    return sb.toString();
}

private void appendPrismHeader(StringBuilder sb) {
    sb.append("dtmc\n\n module jpfModel\n");
}

private void appendPrismStateDeclarations(StringBuilder sb) {
    higheststatenum = states_by_num.size() - 1;
    sb.append("state : [0 ..").append(higheststatenum).append("] init 0;\n");

    if (!props.isEmpty()) {
        ModelState init = states_by_num.get(0);
        for (Proposition p: props) {
            String pstring = convertPropForSpin(p.toString());
            sb.append(pstring).append(": bool init ");
            sb.append(init.getProps().contains(p) ? "true" : "false");
            sb.append(";\n");
        }
    }
}

private void appendPrismEdges(StringBuilder sb) {
    for (ModelState state: states_by_num.values()) {
        int num = state.getNum();
        Set<Integer> edges = model_edges.get(num);
        
        if (edges != null && !edges.isEmpty()) {
            sb.append("[] state = ").append(num).append(" -> ");
            appendPrismEdgeTransitions(sb, num, edges);
            sb.append(";\n");
        }
    }
}

private void appendPrismEdgeTransitions(StringBuilder sb, int fromState, Set<Integer> edges) {
    boolean isFirst = true;
    for (int toState : edges) {
        if (!isFirst) {
            sb.append(" + ");
        } else {
            isFirst = false;
        }
        
        sb.append(printEdge(fromState, toState, output));
        appendPrismPropertyUpdates(sb, toState);
    }
}

private void appendPrismPropertyUpdates(StringBuilder sb, int toState) {
    ModelState toModelState = states_by_num.get(toState);
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        sb.append(" & (").append(pstring).append("'= ");
        sb.append(toModelState.getProps().contains(p) ? "true" : "false");
        sb.append(")");
    }
}

private String generatePromelaModel() {
    StringBuilder sb = new StringBuilder();
    HashMap<Proposition, String> propStringHash = new HashMap<>();
    
    appendPromelaPropertyDeclarations(sb, propStringHash);
    appendPromelaProctypeHeader(sb);
    appendPromelaStates(sb, propStringHash);
    sb.append("}");
    
    return sb.toString();
}

private void appendPromelaPropertyDeclarations(StringBuilder sb, HashMap<Proposition, String> propStringHash) {
    if (!props.isEmpty()) {
        sb.append("bool ");
        int count = 0;
        for (Proposition p : props) {
            String pstring = convertPropForSpin(p.toString());
            sb.append(pstring);
            if (++count < props.size()) {
                sb.append(", ");
            }
            propStringHash.put(p, pstring);
        }
        sb.append("\n\n");
    }
}

private void appendPromelaProctypeHeader(StringBuilder sb) {
    sb.append("active proctype JPFModel()\n{\n");
}

private void appendPromelaStates(StringBuilder sb, HashMap<Proposition, String> propStringHash) {
    for (ModelState state : states_by_num.values()) {
        appendPromelaStateLabel(sb, state.getNum());
        appendPromelaPropertyAssignments(sb, state, propStringHash);
        appendPromelaTransitions(sb, state.getNum());
    }
}

private void appendPromelaStateLabel(StringBuilder sb, int stateNum) {
    String statePrefix = stateNum < 0 ? "end_state" + Math.abs(stateNum) : "state" + stateNum;
    sb.append(statePrefix).append(":\n");
}

private void appendPromelaPropertyAssignments(StringBuilder sb, ModelState state, HashMap<Proposition, String> propStringHash) {
    for (Proposition p : props) {
        String pstring = propStringHash.get(p);
        sb.append("\t").append(pstring).append(" = ");
        sb.append(state.getProps().contains(p) ? "true;\n" : "false;\n");
    }
}

private void appendPromelaTransitions(StringBuilder sb, int stateNum) {
    Set<Integer> edges = model_edges.get(stateNum);
    
    if (edges == null) {
        sb.append("\tprintf(\"end state\\n\");\n");
        return;
    }
    
    if (edges.size() > 1) {
        sb.append("\tif\n");
        for (int to : edges) {
            String targetState = to < 0 ? "end_state" + Math.abs(to) : "state" + to;
            sb.append("\t:: goto ").append(targetState).append(";\n");
        }
        sb.append("\tfi;\n");
    } else {
        for (int to : edges) {
            String targetState = to < 0 ? "end_state" + Math.abs(to) : "state" + to;
            sb.append("\tgoto ").append(targetState).append(";\n");
        }
    }
}

private String generateDefaultModel() {
    StringBuilder sb = new StringBuilder();
    appendDefaultHeader(sb);
    appendDefaultStates(sb);
    appendDefaultEdges(sb);
    return sb.toString();
}

private void appendDefaultHeader(StringBuilder sb) {
    sb.append("MODEL PRODUCED BY AJPF\n");
    sb.append("Model States:\n");
    sb.append("=============\n\n");
}

private void appendDefaultStates(StringBuilder sb) {
    for (ModelState state : states_by_num.values()) {
        sb.append(state.toVerboseString()).append("\n");
        appendDefaultStateProperties(sb, state);
    }
}

private void appendDefaultStateProperties(StringBuilder sb, ModelState state) {
    for (Proposition p : props) {
        String pstring = p.toString();
        sb.append("\t").append(pstring).append(" = ");
        sb.append(state.getProps().contains(p) ? "true;\n" : "false;\n");
    }
}

private void appendDefaultEdges(StringBuilder sb) {
    sb.append("\nModel Edges:\n");
    sb.append("=============\n\n");
    
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            sb.append(printEdge(from, to, output));
        }
    }
}