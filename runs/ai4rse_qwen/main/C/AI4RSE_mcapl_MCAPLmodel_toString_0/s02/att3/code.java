public String toString() {
    determineOutputFormat();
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

private void determineOutputFormat() {
    if (config.containsKey("ajpf.target_modelchecker")) {
        String checker = config.getProperty("ajpf.target_modelchecker");
        if ("spin".equals(checker)) {
            output = OutputFormat.Promela;
        } else if ("prism".equals(checker)) {
            output = OutputFormat.Prism;
        }
    }
}

private String generatePrismModel() {
    StringBuilder s = new StringBuilder();
    s.append("dtmc\n\n module jpfModel\n");
    s.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    higheststatenum = states_by_num.size() - 1;

    appendPrismProperties(s);
    appendPrismEdges(s);
    
    s.append("endmodule");
    return s.toString();
}

private void appendPrismProperties(StringBuilder s) {
    if (props.isEmpty()) return;
    
    ModelState init = states_by_num.get(0);
    for (Proposition p: props) {
        String pstring = convertPropForSpin(p.toString());
        if (init.getProps().contains(p)) {
            s.append(pstring).append(": bool init true;\n");
        } else {
            s.append(pstring).append(": bool init false;\n");
        }
    }
}

private void appendPrismEdges(StringBuilder s) {
    for (ModelState state: states_by_num.values()) {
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
    for (int to: edges) {
        if (!isFirst) {
            s.append(" + ");
        } else {
            isFirst = false;
        }
        s.append(printEdge(from, to, output));
        appendPrismPropertyUpdates(s, to);
    }
}

private void appendPrismPropertyUpdates(StringBuilder s, int to) {
    for (Proposition p: props) {
        ModelState toState = states_by_num.get(to);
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
    Map<Proposition, String> propStringMap = new HashMap<>();
    
    appendPromelaPropertyDeclarations(s, propStringMap);
    s.append("active proctype JPFModel()\n{\n");
    appendPromelaStates(s, propStringMap);
    s.append("}");
    return s.toString();
}

private void appendPromelaPropertyDeclarations(StringBuilder s, Map<Proposition, String> propStringMap) {
    if (props.isEmpty()) return;
    
    s.append("bool ");
    int i = 1;
    for (Proposition p: props) {
        String pstring = convertPropForSpin(p.toString());
        s.append(pstring);
        if (i < props.size()) {
            s.append(", ");
        }
        propStringMap.put(p, pstring);
        i++;
    }
    s.append("\n\n");
}

private void appendPromelaStates(StringBuilder s, Map<Proposition, String> propStringMap) {
    for (ModelState state: states_by_num.values()) {
        int num = state.getNum();
        s.append(getStateLabel(num)).append(":\n");
        
        appendPromelaPropertyAssignments(s, state, propStringMap);
        
        Set<Integer> edges = model_edges.get(num);
        if (edges != null) {
            appendPromelaEdgeTransitions(s, edges);
        } else {
            s.append("\tprintf(\"end state\\n\");\n");
        }
    }
}

private void appendPromelaPropertyAssignments(StringBuilder s, ModelState state, Map<Proposition, String> propStringMap) {
    for (Proposition p: props) {
        String pstring = propStringMap.get(p);
        s.append("\t").append(pstring).append(" = ");
        if (state.getProps().contains(p)) {
            s.append("true;\n");
        } else {
            s.append("false;\n");
        }
    }
}

private void appendPromelaEdgeTransitions(StringBuilder s, Set<Integer> edges) {
    if (edges.size() > 1) {
        s.append("\tif\n");
        for (int to: edges) {
            s.append("\t:: goto ").append(getStateLabel(to)).append(";\n");
        }
        s.append("\tfi;\n");
    } else {
        for (int to: edges) {
            s.append("\tgoto ").append(getStateLabel(to)).append(";\n");
        }
    }
}

private String getStateLabel(int num) {
    return (num < 0) ? "end_state" + Math.abs(num) : "state" + num;
}

private String generateDefaultModel() {
    StringBuilder s = new StringBuilder();
    s.append("MODEL PRODUCED BY AJPF\n");
    s.append("Model States:\n");
    s.append("=============\n\n");
    
    appendDefaultStates(s);
    appendDefaultEdges(s);
    
    return s.toString();
}

private void appendDefaultStates(StringBuilder s) {
    for (ModelState state: states_by_num.values()) {
        s.append(state.toVerboseString()).append("\n");
        for (Proposition p: props) {
            String pstring = p.toString();
            s.append("\t").append(pstring).append(" = ");
            if (state.getProps().contains(p)) {
                s.append("true;\n");
            } else {
                s.append("false;\n");
            }
        }
    }
}

private void appendDefaultEdges(StringBuilder s) {
    s.append("\nModel Edges:\n");
    s.append("=============\n\n");
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            s.append(printEdge(from, to, output));
        }
    }
}