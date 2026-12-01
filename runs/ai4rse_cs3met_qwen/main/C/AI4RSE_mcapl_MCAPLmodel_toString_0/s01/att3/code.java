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
    sb.append("dtmc\n\n module jpfModel\n");
    
    int stateCount = states_by_num.size();
    sb.append("state : [0 ..").append(stateCount - 1).append("] init 0;\n");
    higheststatenum = stateCount - 1;

    appendPrismPropositionDeclarations(sb);
    appendPrismTransitions(sb);
    
    sb.append("endmodule");
    return sb.toString();
}

private void appendPrismPropositionDeclarations(StringBuilder sb) {
    if (props.isEmpty()) {
        return;
    }
    
    ModelState initState = states_by_num.get(0);
    for (Proposition p: props) {
        String propName = convertPropForSpin(p.toString());
        String initialValue = initState.getProps().contains(p) ? "true" : "false";
        sb.append(propName).append(": bool init ").append(initialValue).append(";\n");
    }
}

private void appendPrismTransitions(StringBuilder sb) {
    for (ModelState state: states_by_num.values()) {
        int fromState = state.getNum();
        Set<Integer> edges = model_edges.get(fromState);
        
        if (edges == null || edges.isEmpty()) {
            continue;
        }
        
        sb.append("[] state = ").append(fromState).append(" -> ");
        appendPrismTransitionChoices(sb, fromState, edges);
        sb.append(";\n");
    }
}

private void appendPrismTransitionChoices(StringBuilder sb, int fromState, Set<Integer> edges) {
    boolean first = true;
    for (int toState : edges) {
        if (!first) {
            sb.append(" + ");
        }
        first = false;
        
        sb.append(printEdge(fromState, toState, output));
        appendPrismPropositionUpdates(sb, toState);
    }
}

private void appendPrismPropositionUpdates(StringBuilder sb, int toStateNum) {
    ModelState toState = states_by_num.get(toStateNum);
    for (Proposition p: props) {
        String propName = convertPropForSpin(p.toString());
        String newValue = toState.getProps().contains(p) ? "true" : "false";
        sb.append(" & (").append(propName).append("'= ").append(newValue).append(")");
    }
}

private String generatePromelaModel() {
    StringBuilder sb = new StringBuilder();
    HashMap<Proposition, String> propStringMap = buildPropositionMap();
    
    appendPromelaPropositionDeclarations(sb, propStringMap);
    sb.append("active proctype JPFModel()\n{\n");
    
    for (ModelState state: states_by_num.values()) {
        appendPromelaState(sb, state, propStringMap);
    }
    
    sb.append("}");
    return sb.toString();
}

private HashMap<Proposition, String> buildPropositionMap() {
    HashMap<Proposition, String> map = new HashMap<>();
    for (Proposition p: props) {
        map.put(p, convertPropForSpin(p.toString()));
    }
    return map;
}

private void appendPromelaPropositionDeclarations(StringBuilder sb, 
                                                  HashMap<Proposition, String> propStringMap) {
    if (props.isEmpty()) {
        return;
    }
    
    sb.append("bool ");
    int count = 0;
    for (String propString : propStringMap.values()) {
        sb.append(propString);
        if (++count < props.size()) {
            sb.append(", ");
        }
    }
    sb.append("\n\n");
}

private void appendPromelaState(StringBuilder sb, ModelState state,
                               HashMap<Proposition, String> propStringMap) {
    String stateLabel = getStateLabel(state.getNum());
    sb.append(stateLabel).append(":\n");
    
    appendPromelaPropositionAssignments(sb, state, propStringMap);
    appendPromelaTransitions(sb, state.getNum());
}

private String getStateLabel(int stateNum) {
    if (stateNum < 0) {
        return "end_state" + Math.abs(stateNum);
    } else {
        return "state" + stateNum;
    }
}

private void appendPromelaPropositionAssignments(StringBuilder sb, ModelState state,
                                                 HashMap<Proposition, String> propStringMap) {
    for (Proposition p: props) {
        String propName = propStringMap.get(p);
        String value = state.getProps().contains(p) ? "true" : "false";
        sb.append("\t").append(propName).append(" = ").append(value).append(";\n");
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
        for (int targetState : edges) {
            sb.append("\t:: goto ").append(getStateLabel(targetState)).append(";\n");
        }
        sb.append("\tfi;\n");
    } else {
        for (int targetState : edges) {
            sb.append("\tgoto ").append(getStateLabel(targetState)).append(";\n");
        }
    }
}

private String generateDefaultModel() {
    StringBuilder sb = new StringBuilder();
    sb.append("MODEL PRODUCED BY AJPF\n")
      .append("Model States:\n")
      .append("=============\n\n");
    
    for (ModelState state: states_by_num.values()) {
        sb.append(state.toVerboseString()).append("\n");
        appendDefaultPropositionValues(sb, state);
    }
    
    sb.append("\nModel Edges:\n=============\n\n");
    appendDefaultEdges(sb);
    
    return sb.toString();
}

private void appendDefaultPropositionValues(StringBuilder sb, ModelState state) {
    for (Proposition p: props) {
        String propName = p.toString();
        String value = state.getProps().contains(p) ? "true" : "false";
        sb.append("\t").append(propName).append(" = ").append(value).append(";\n");
    }
}

private void appendDefaultEdges(StringBuilder sb) {
    for (Map.Entry<Integer, Set<Integer>> entry : model_edges.entrySet()) {
        int from = entry.getKey();
        for (int to : entry.getValue()) {
            sb.append(printEdge(from, to, output));
        }
    }
}