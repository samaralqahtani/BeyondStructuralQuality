public String toString() {
    configureOutputFormat();
    return generateModelString();
}

private void configureOutputFormat() {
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
        default:
            return generateDefaultModel();
    }
}

private String generatePrismModel() {
    StringBuilder sb = new StringBuilder();
    sb.append("dtmc\n\n module jpfModel\n");
    sb.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    
    higheststatenum = states_by_num.size() - 1;

    appendPrismProperties(sb);
    appendPrismTransitions(sb);
    sb.append("endmodule");
    
    return sb.toString();
}

private void appendPrismProperties(StringBuilder sb) {
    if (props.isEmpty()) {
        return;
    }
    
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
        
        if (edges == null || edges.isEmpty()) {
            continue;
        }
        
        sb.append("[] state = ").append(num).append(" -> ");
        boolean isFirstEdge = true;
        
        for (int to: edges) {
            if (!isFirstEdge) {
                sb.append(" + ");
            } else {
                isFirstEdge = false;
            }
            
            sb.append(printEdge(num, to, output));
            appendPropertyUpdates(sb, to);
        }
        sb.append(";\n");
    }
}

private void appendPropertyUpdates(StringBuilder sb, int toStateNum) {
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
    
    Map<Proposition, String> propStringMap = new HashMap<>();
    appendPromelaDeclarations(sb, propStringMap);
    appendPromelaProcessDefinition(sb, propStringMap);
    
    return sb.toString();
}

private void appendPromelaDeclarations(StringBuilder sb, Map<Proposition, String> propStringMap) {
    if (props.isEmpty()) {
        return;
    }
    
    sb.append("bool ");
    int count = 0;
    for (Proposition p: props) {
        String pstring = convertPropForSpin(p.toString());
        sb.append(pstring);
        propStringMap.put(p, pstring);
        
        count++;
        if (count < props.size()) {
            sb.append(", ");
        }
    }
    sb.append("\n\n");
}

private void appendPromelaProcessDefinition(StringBuilder sb, Map<Proposition, String> propStringMap) {
    sb.append("active proctype JPFModel()\n{\n");
    
    for (ModelState state: states_by_num.values()) {
        appendPromelaStateDefinition(sb, state, propStringMap);
    }
    
    sb.append("}");
}

private void appendPromelaStateDefinition(StringBuilder sb, ModelState state, Map<Proposition, String> propStringMap) {
    int num = state.getNum();
    sb.append(getStateLabel(num)).append(":\n");
    
    appendPromelaPropertyAssignments(sb, state, propStringMap);
    appendPromelaTransitions(sb, num);
}

private void appendPromelaPropertyAssignments(StringBuilder sb, ModelState state, Map<Proposition, String> propStringMap) {
    for (Proposition p: props) {
        String pstring = propStringMap.get(p);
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
        for (int to: edges) {
            sb.append("\t:: goto ").append(getStateLabel(to)).append(";\n");
        }
        sb.append("\tfi;\n");
    } else {
        for (int to: edges) {
            sb.append("\tgoto ").append(getStateLabel(to)).append(";\n");
        }
    }
}

private String getStateLabel(int stateNum) {
    return stateNum < 0 ? "end_state" + Math.abs(stateNum) : "state" + stateNum;
}

private String generateDefaultModel() {
    StringBuilder sb = new StringBuilder();
    sb.append("MODEL PRODUCED BY AJPF\n");
    sb.append("Model States:\n");
    sb.append("=============\n\n");
    
    appendDefaultStates(sb);
    sb.append("\n");
    sb.append("Model Edges:\n");
    sb.append("=============\n\n");
    appendDefaultEdges(sb);
    
    return sb.toString();
}

private void appendDefaultStates(StringBuilder sb) {
    for (ModelState state: states_by_num.values()) {
        sb.append(state.toVerboseString()).append("\n");
        appendDefaultProperties(sb, state);
    }
}

private void appendDefaultProperties(StringBuilder sb, ModelState state) {
    for (Proposition p: props) {
        String pstring = p.toString();
        sb.append("\t").append(pstring).append(" = ");
        sb.append(state.getProps().contains(p) ? "true;\n" : "false;\n");
    }
}

private void appendDefaultEdges(StringBuilder sb) {
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            sb.append(printEdge(from, to, output));
        }
    }
}