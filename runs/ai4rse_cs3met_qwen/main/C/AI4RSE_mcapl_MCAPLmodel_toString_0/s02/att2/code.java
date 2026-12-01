public String toString() {
    updateOutputFormat();
    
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

private void updateOutputFormat() {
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
    StringBuilder s = new StringBuilder();
    s.append("dtmc\n\n module jpfModel\n");
    s.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    
    higheststatenum = states_by_num.size() - 1;

    appendPrismPropositions(s);
    appendPrismTransitions(s);
    s.append("endmodule");
    
    return s.toString();
}

private void appendPrismPropositions(StringBuilder s) {
    if (props.isEmpty()) {
        return;
    }
    
    ModelState init = states_by_num.get(0);
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        if (init.getProps().contains(p)) {
            s.append(pstring).append(": bool init true;\n");
        } else {
            s.append(pstring).append(": bool init false;\n");
        }
    }
}

private void appendPrismTransitions(StringBuilder s) {
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        Set<Integer> edges = model_edges.get(num);
        
        if (edges != null) {
            s.append("[] state = ").append(num).append(" -> ");
            appendPrismEdgeTransitions(s, num, edges);
            s.append(";\n");
        }
    }
}

private void appendPrismEdgeTransitions(StringBuilder s, int from, Set<Integer> edges) {
    boolean isFirst = true;
    for (int to : edges) {
        if (!isFirst) {
            s.append(" + ");
        } else {
            isFirst = false;
        }
        
        s.append(printEdge(from, to, output));
        appendPrismPropositionUpdates(s, to);
    }
}

private void appendPrismPropositionUpdates(StringBuilder s, int to) {
    ModelState toState = states_by_num.get(to);
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        if (toState.getProps().contains(p)) {
            s.append(" & (").append(pstring).append("'= true)");
        } else {
            s.append(" & (").append(pstring).append("'= false)");
        }
    }
}

private String generatePromelaModel() {
    StringBuilder s = new StringBuilder();
    Map<Proposition, String> propStrings = createPropositionStringMap(s);
    
    s.append("active proctype JPFModel()\n{\n");
    
    for (ModelState state : states_by_num.values()) {
        appendPromelaState(s, state, propStrings);
    }
    
    s.append("}");
    return s.toString();
}

private Map<Proposition, String> createPropositionStringMap(StringBuilder s) {
    if (props.isEmpty()) {
        return new HashMap<>();
    }
    
    Map<Proposition, String> propStrings = new HashMap<>();
    s.append("bool ");
    
    int count = 0;
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        s.append(pstring);
        
        if (++count < props.size()) {
            s.append(", ");
        }
        
        propStrings.put(p, pstring);
    }
    
    s.append("\n\n");
    return propStrings;
}

private void appendPromelaState(StringBuilder s, ModelState state, Map<Proposition, String> propStrings) {
    int num = state.getNum();
    appendStateLabel(s, num);
    s.append(":\n");
    
    appendPromelaPropositions(s, state, propStrings);
    appendPromelaTransitions(s, state.getNum());
}

private void appendPromelaPropositions(StringBuilder s, ModelState state, Map<Proposition, String> propStrings) {
    for (Proposition p : props) {
        String pstring = propStrings.get(p);
        s.append("\t").append(pstring).append(" = ");
        
        if (state.getProps().contains(p)) {
            s.append("true;\n");
        } else {
            s.append("false;\n");
        }
    }
}

private void appendPromelaTransitions(StringBuilder s, int stateNum) {
    Set<Integer> edges = model_edges.get(stateNum);
    
    if (edges == null) {
        s.append("\tprintf(\"end state\\n\");\n");
        return;
    }
    
    if (edges.size() > 1) {
        s.append("\tif\n");
        for (int to : edges) {
            s.append("\t:: goto ");
            appendTargetState(s, to);
            s.append(";\n");
        }
        s.append("\tfi;\n");
    } else {
        for (int to : edges) {
            s.append("\tgoto ");
            appendTargetState(s, to);
            s.append(";\n");
        }
    }
}

private void appendStateLabel(StringBuilder s, int num) {
    if (num < 0) {
        s.append("end_state").append(Math.abs(num));
    } else {
        s.append("state").append(num);
    }
}

private void appendTargetState(StringBuilder s, int to) {
    if (to < 0) {
        s.append("end_state").append(Math.abs(to));
    } else {
        s.append("state").append(to);
    }
}

private String generateDefaultModel() {
    StringBuilder s = new StringBuilder();
    s.append("MODEL PRODUCED BY AJPF\n");
    s.append("Model States:\n");
    s.append("=============\n\n");
    
    appendDefaultStates(s);
    s.append("\n");
    s.append("Model Edges:\n");
    s.append("=============\n\n");
    appendDefaultEdges(s);
    
    return s.toString();
}

private void appendDefaultStates(StringBuilder s) {
    for (ModelState state : states_by_num.values()) {
        s.append(state.toVerboseString()).append("\n");
        appendDefaultPropositions(s, state);
    }
}

private void appendDefaultPropositions(StringBuilder s, ModelState state) {
    for (Proposition p : props) {
        String pstring = p.toString();
        s.append("\t").append(pstring).append(" = ");
        
        if (state.getProps().contains(p)) {
            s.append("true;\n");
        } else {
            s.append("false;\n");
        }
    }
}

private void appendDefaultEdges(StringBuilder s) {
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            s.append(printEdge(from, to, output));
        }
    }
}