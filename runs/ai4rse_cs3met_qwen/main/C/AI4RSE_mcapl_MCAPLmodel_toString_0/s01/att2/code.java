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
    higheststatenum = states_by_num.size() - 1;
}

private void appendPrismStateDeclarations(StringBuilder sb) {
    sb.append("state : [0 ..").append(higheststatenum).append("] init 0;\n");
    
    if (!props.isEmpty()) {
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

private void appendPrismEdgeTransitions(StringBuilder sb, int from, Set<Integer> edges) {
    boolean isFirst = true;
    for (int to: edges) {
        if (!isFirst) {
            sb.append(" + ");
        }
        isFirst = false;
        
        sb.append(printEdge(from, to, output));
        appendPrismPropositionUpdates(sb, to);
    }
}

private void appendPrismPropositionUpdates(StringBuilder sb, int toStateNum) {
    ModelState toState = states_by_num.get(toStateNum);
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
    HashMap<Proposition, String> propStringMap = new HashMap<>();
    
    appendPromelaPropositionDeclarations(sb, propStringMap);
    appendPromelaProctypeHeader(sb);
    appendPromelaStates(sb, propStringMap);
    sb.append("}");
    
    return sb.toString();
}

private void appendPromelaPropositionDeclarations(StringBuilder sb, 
                                                  HashMap<Proposition, String> propStringMap) {
    if (!props.isEmpty()) {
        sb.append("bool ");
        int count = 1;
        for (Proposition p: props) {
            String pstring = convertPropForSpin(p.toString());
            sb.append(pstring);
            if (count < props.size()) {
                sb.append(", ");
            }
            count++;
            propStringMap.put(p, pstring);
        }
        sb.append("\n\n");
    }
}

private void appendPromelaProctypeHeader(StringBuilder sb) {
    sb.append("active proctype JPFModel()\n{\n");
}

private void appendPromelaStates(StringBuilder sb, HashMap<Proposition, String> propStringMap) {
    for (ModelState state: states_by_num.values()) {
        int num = state.getNum();
        appendPromelaStateLabel(sb, num);
        sb.append(":\n");
        
        appendPromelaPropositionAssignments(sb, state, propStringMap);
        appendPromelaTransitions(sb, num);
    }
}

private void appendPromelaStateLabel(StringBuilder sb, int stateNum) {
    if (stateNum < 0) {
        sb.append("end_state").append(Math.abs(stateNum));
    } else {
        sb.append("state").append(stateNum);
    }
}

private void appendPromelaPropositionAssignments(StringBuilder sb, ModelState state,
                                                 HashMap<Proposition, String> propStringMap) {
    for (Proposition p: props) {
        String pstring = propStringMap.get(p);
        sb.append("\t").append(pstring).append(" = ");
        if (state.getProps().contains(p)) {
            sb.append("true;\n");
        } else {
            sb.append("false;\n");
        }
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
        for (int to: edges) {
            appendPromelaGotoStatement(sb, to);
        }
        sb.append("\tfi;\n");
    } else {
        for (int to: edges) {
            appendPromelaGotoStatement(sb, to);
        }
    }
}

private void appendPromelaGotoStatement(StringBuilder sb, int targetState) {
    sb.append("\t:: goto ");
    if (targetState < 0) {
        sb.append("end_state").append(Math.abs(targetState));
    } else {
        sb.append("state").append(targetState);
    }
    sb.append(";\n");
}

private String generateDefaultModel() {
    StringBuilder sb = new StringBuilder();
    appendDefaultHeader(sb);
    appendDefaultStates(sb);
    appendDefaultEdges(sb);
    return sb.toString();
}

private void appendDefaultHeader(StringBuilder sb) {
    sb.append("MODEL PRODUCED BY AJPF\n")
      .append("Model States:\n")
      .append("=============\n\n");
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
    sb.append("\n")
      .append("Model Edges:\n")
      .append("=============\n\n");
      
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            sb.append(printEdge(from, to, output));
        }
    }
}