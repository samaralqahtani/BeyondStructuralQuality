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
        
        if (edges != null) {
            sb.append("[] state = ").append(num).append(" -> ");
            appendPrismTransitionEdges(sb, num, edges);
            sb.append(";\n");
        }
    }
}

private void appendPrismTransitionEdges(StringBuilder sb, int fromState, Set<Integer> edges) {
    boolean isFirst = true;
    for (int toState: edges) {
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
    for (Proposition p: props) {
        String pstring = convertPropForSpin(p.toString());
        if (toModelState.getProps().contains(p)) {
            sb.append(" & (").append(pstring).append("'= true)");
        } else {
            sb.append(" & (").append(pstring).append("'= false)");
        }
    }
}

private String generatePromelaModel() {
    StringBuilder sb = new StringBuilder();
    HashMap<Proposition, String> propStringMap = new HashMap<>();
    
    appendPromelaProperties(sb, propStringMap);
    appendPromelaProctypeHeader(sb);
    appendPromelaStates(sb, propStringMap);
    sb.append("}");
    return sb.toString();
}

private void appendPromelaProperties(StringBuilder sb, HashMap<Proposition, String> propStringMap) {
    if (props.isEmpty()) return;
    
    sb.append("bool ");
    int count = 0;
    for (Proposition p: props) {
        String pstring = convertPropForSpin(p.toString());
        sb.append(pstring);
        if (++count < props.size()) {
            sb.append(", ");
        }
        propStringMap.put(p, pstring);
    }
    sb.append("\n\n");
}

private void appendPromelaProctypeHeader(StringBuilder sb) {
    sb.append("active proctype JPFModel()\n{\n");
}

private void appendPromelaStates(StringBuilder sb, HashMap<Proposition, String> propStringMap) {
    for (ModelState state: states_by_num.values()) {
        appendPromelaStateLabel(sb, state.getNum());
        appendPromelaStateProperties(sb, state, propStringMap);
        appendPromelaStateTransitions(sb, state.getNum());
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

private void appendPromelaStateProperties(StringBuilder sb, ModelState state, 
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

private void appendPromelaStateTransitions(StringBuilder sb, int stateNum) {
    Set<Integer> edges = model_edges.get(stateNum);
    if (edges == null) {
        sb.append("\tprintf(\"end state\\n\");\n");
        return;
    }
    
    if (edges.size() > 1) {
        sb.append("\tif\n");
        for (int to: edges) {
            sb.append("\t:: goto ");
            appendPromelaGotoTarget(sb, to);
            sb.append(";\n");
        }
        sb.append("\tfi;\n");
    } else {
        for (int to: edges) {
            sb.append("\tgoto ");
            appendPromelaGotoTarget(sb, to);
            sb.append(";\n");
        }
    }
}

private void appendPromelaGotoTarget(StringBuilder sb, int targetState) {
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
        appendDefaultStateProperties(sb, state);
    }
}

private void appendDefaultStateProperties(StringBuilder sb, ModelState state) {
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