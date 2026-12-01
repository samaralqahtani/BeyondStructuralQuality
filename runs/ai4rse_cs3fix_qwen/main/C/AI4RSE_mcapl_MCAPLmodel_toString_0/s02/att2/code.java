public String toString() {
    updateOutputFormatFromConfig();
    
    switch (output) {
        case Prism:    
            return generatePrismModel();
        case Promela:
            return generatePromelaModel();
        case Default:
        default:
            return generateDefaultModel();
    }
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

private String generatePrismModel() {
    StringBuilder sb = new StringBuilder();
    appendPrismHeader(sb);
    appendPrismVariables(sb);
    appendPrismTransitions(sb);
    sb.append("endmodule");
    return sb.toString();
}

private void appendPrismHeader(StringBuilder sb) {
    sb.append("dtmc\n\n module jpfModel\n");
    sb.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    higheststatenum = states_by_num.size() - 1;
}

private void appendPrismVariables(StringBuilder sb) {
    if (props.isEmpty()) return;
    
    ModelState init = states_by_num.get(0);
    for (Proposition p: props) {
        String pstring = convertPropForSpin(p.toString());
        if (init.getProps().contains(p)) {
            sb.append(pstring).append(": bool init true;\n");
        } else {
            sb.append(pstring).append(": bool init false;\n");
        }
    }
}

private void appendPrismTransitions(StringBuilder sb) {
    for (ModelState state: states_by_num.values()) {
        int num = state.getNum();
        Set<Integer> edges = model_edges.get(num);
        if (edges == null) continue;
        
        sb.append("[] state = ").append(num).append(" -> ");
        boolean isFirstEdge = true;
        for (int to: edges) {
            if (!isFirstEdge) {
                sb.append(" + ");
            } else {
                isFirstEdge = false;
            }
            sb.append(printEdge(num, to, output));
            appendPrismPropositionUpdates(sb, to);
        }
        sb.append(";\n");
    }
}

private void appendPrismPropositionUpdates(StringBuilder sb, int to) {
    ModelState toState = states_by_num.get(to);
    for (Proposition p: props) {
        String pstring = convertPropForSpin(p.toString());
        if (toState.getProps().contains(p)) {
            sb.append(" & (").append(pstring).append("'= true)");
        } else {
            sb.append(" & (").append(pstring).append("'= false)");
        }
    }
}

private String generatePromelaModel() {
    StringBuilder sb = new StringBuilder();
    HashMap<Proposition, String> propStrings = buildPropositionStringMap(sb);
    appendPromelaProctypeHeader(sb);
    appendPromelaStates(sb, propStrings);
    sb.append("}");
    return sb.toString();
}

private HashMap<Proposition, String> buildPropositionStringMap(StringBuilder sb) {
    HashMap<Proposition, String> propStrings = new HashMap<>();
    if (props.isEmpty()) return propStrings;
    
    sb.append("bool ");
    int count = 1;
    for (Proposition p: props) {
        String pstring = convertPropForSpin(p.toString());
        sb.append(pstring);
        if (count < props.size()) {
            sb.append(", ");
        }
        propStrings.put(p, pstring);
        count++;
    }
    sb.append("\n\n");
    return propStrings;
}

private void appendPromelaProctypeHeader(StringBuilder sb) {
    sb.append("active proctype JPFModel()\n{\n");
}

private void appendPromelaStates(StringBuilder sb, HashMap<Proposition, String> propStrings) {
    for (ModelState state: states_by_num.values()) {
        appendPromelaStateLabel(sb, state.getNum());
        appendPromelaPropositionAssignments(sb, state, propStrings);
        appendPromelaTransitions(sb, state.getNum());
    }
}

private void appendPromelaStateLabel(StringBuilder sb, int stateNum) {
    if (stateNum < 0) {
        sb.append("end_state").append(Math.abs(stateNum));
    } else {
        sb.append("state").append(stateNum);
    }
    sb.append(":\n");
}

private void appendPromelaPropositionAssignments(StringBuilder sb, ModelState state, 
                                                 HashMap<Proposition, String> propStrings) {
    for (Proposition p: props) {
        String pstring = propStrings.get(p);
        sb.append("\t").append(pstring).append(" = ");
        if (state.getProps().contains(p)) {
            sb.append("true;\n");
        } else {
            sb.append("false;\n");
        }
    }
}

private void appendPromelaTransitions(StringBuilder sb, int fromState) {
    Set<Integer> edges = model_edges.get(fromState);
    if (edges == null) {
        sb.append("\tprintf(\"end state\\n\");\n");
        return;
    }
    
    if (edges.size() > 1) {
        sb.append("\tif\n");
        for (int to: edges) {
            sb.append("\t:: goto ");
            appendPromelaTargetState(sb, to);
            sb.append(";\n");
        }
        sb.append("\tfi;\n");
    } else {
        for (int to: edges) {
            sb.append("\tgoto ");
            appendPromelaTargetState(sb, to);
            sb.append(";\n");
        }
    }
}

private void appendPromelaTargetState(StringBuilder sb, int targetState) {
    if (targetState < 0) {
        sb.append("end_state").append(Math.abs(targetState));
    } else {
        sb.append("state").append(targetState);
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
    for (ModelState state: states_by_num.values()) {
        sb.append(state.toVerboseString()).append("\n");
        appendDefaultPropositionValues(sb, state);
    }
}

private void appendDefaultPropositionValues(StringBuilder sb, ModelState state) {
    for (Proposition p: props) {
        String pstring = p.toString();
        sb.append("\t").append(pstring).append(" = ");
        if (state.getProps().contains(p)) {
            sb.append("true;\n");
        } else {
            sb.append("false;\n");
        }
    }
}

private void appendDefaultEdges(StringBuilder sb) {
    sb.append("\n");
    sb.append("Model Edges:\n");
    sb.append("=============\n\n");
    
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            sb.append(printEdge(from, to, output));
        }
    }
}