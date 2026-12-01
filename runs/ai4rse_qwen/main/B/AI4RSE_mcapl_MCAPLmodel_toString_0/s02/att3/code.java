public String toString() {
    updateOutputFormat();
    
    switch (output) {
        case Prism:    
            return buildPrismModel();
        case Promela:
            return buildPromelaModel();
        case Default:
            return buildDefaultModel();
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

private String buildPrismModel() {
    StringBuilder s = new StringBuilder();
    s.append("dtmc\n\n module jpfModel\n");
    s.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    
    higheststatenum = states_by_num.size() - 1;

    if (!props.isEmpty()) {
        ModelState init = states_by_num.get(0);
        appendPrismPropositionDeclarations(s, init);
    }
    
    appendPrismEdges(s);
    s.append("endmodule");
    return s.toString();
}

private void appendPrismPropositionDeclarations(StringBuilder s, ModelState init) {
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
    boolean initialEdge = true;
    for (int to: edges) {
        if (!initialEdge) {
            s.append(" + ");
        } else {
            initialEdge = false;
        }
        s.append(printEdge(from, to, output));
        appendPrismPropositionUpdates(s, to);
    }
}

private void appendPrismPropositionUpdates(StringBuilder s, int to) {
    ModelState toState = states_by_num.get(to);
    for (Proposition p: props) {
        String pstring = convertPropForSpin(p.toString());
        if (toState.getProps().contains(p)) {
            s.append(" & (").append(pstring).append("'= true)");
        } else {
            s.append(" & (").append(pstring).append("'= false)");
        }
    }
}

private String buildPromelaModel() {
    StringBuilder s = new StringBuilder();
    HashMap<Proposition, String> propStringHash = buildPromelaPropositionDeclarations(s);
                    
    s.append("active proctype JPFModel()\n{\n");
    appendPromelaStates(s, propStringHash);
    s.append("}");
    return s.toString();
}

private HashMap<Proposition, String> buildPromelaPropositionDeclarations(StringBuilder s) {
    HashMap<Proposition, String> propStringHash = new HashMap<>();
    if (!props.isEmpty()) {
        buildPropositionDeclarationList(s, propStringHash);
        s.append("\n\n");
    }
    return propStringHash;
}

private void buildPropositionDeclarationList(StringBuilder s, HashMap<Proposition, String> propStringHash) {
    s.append("bool ");
    int i = 1;
    for (Proposition p: props) {
        String pstring = convertPropForSpin(p.toString());
        s.append(pstring);
        if (i < props.size()) {
            s.append(", ");
            i++;
        }
        propStringHash.put(p, pstring);
    }
}

private void appendPromelaStates(StringBuilder s, HashMap<Proposition, String> propStringHash) {
    for (ModelState state: states_by_num.values()) {
        appendSinglePromelaState(s, state, propStringHash);
    }
}

private void appendSinglePromelaState(StringBuilder s, ModelState state, 
        HashMap<Proposition, String> propStringHash) {
    appendPromelaStateLabel(s, state.getNum());
    s.append(":\n");
    appendPromelaPropositionAssignments(s, state, propStringHash);
    appendPromelaTransitions(s, state.getNum());
}

private void appendPromelaStateLabel(StringBuilder s, int stateNum) {
    String prefix = stateNum < 0 ? "end_state" : "state";
    int suffix = stateNum < 0 ? Math.abs(stateNum) : stateNum;
    s.append(prefix).append(suffix);
}

private void appendPromelaPropositionAssignments(StringBuilder s, ModelState state, 
        HashMap<Proposition, String> propStringHash) {
    for (Proposition p: props) {
        String pstring = propStringHash.get(p);
        s.append("\t").append(pstring).append(" = ");
        s.append(state.getProps().contains(p) ? "true;\n" : "false;\n");
    }
}

private void appendPromelaTransitions(StringBuilder s, int stateNum) {
    Set<Integer> edges = model_edges.get(stateNum);
    if (edges != null) {
        appendPromelaChoiceTransitions(s, edges);
    } else {
        s.append("\tprintf(\"end state\\n\");\n");
    }
}

private void appendPromelaChoiceTransitions(StringBuilder s, Set<Integer> edges) {
    if (edges.size() > 1) {
        s.append("\tif\n");
        appendAllGotoStatements(s, edges);
        s.append("\tfi;\n");
    } else {
        appendAllGotoStatements(s, edges);
    }
}

private void appendAllGotoStatements(StringBuilder s, Set<Integer> edges) {
    for (int to: edges) {
        appendPromelaGotoStatement(s, to);
    }
}

private void appendPromelaGotoStatement(StringBuilder s, int targetState) {
    String prefix = targetState < 0 ? "end_state" : "state";
    int suffix = targetState < 0 ? Math.abs(targetState) : targetState;
    s.append("\t:: goto ").append(prefix).append(suffix).append(";\n");
}

private String buildDefaultModel() {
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
    for (ModelState state: states_by_num.values()) {
        s.append(state.toVerboseString()).append("\n");
        appendDefaultPropositions(s, state);
    }
}

private void appendDefaultPropositions(StringBuilder s, ModelState state) {
    for (Proposition p: props) {
        String pstring = p.toString();
        s.append("\t").append(pstring).append(" = ");
        s.append(state.getProps().contains(p) ? "true;\n" : "false;\n");
    }
}

private void appendDefaultEdges(StringBuilder s) {
    for (Map.Entry<Integer, Set<Integer>> entry : model_edges.entrySet()) {
        int from = entry.getKey();
        for (int to : entry.getValue()) {
            s.append(printEdge(from, to, OutputFormat.Default));
        }
    }
}