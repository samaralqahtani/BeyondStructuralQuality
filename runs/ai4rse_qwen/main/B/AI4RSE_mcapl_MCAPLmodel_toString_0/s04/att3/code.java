public String toString() {
    updateOutputFormatFromConfig();
    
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
    StringBuilder s = new StringBuilder();
    s.append("dtmc\n\n module jpfModel\n");
    
    s.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    
    higheststatenum = states_by_num.size() - 1;

    appendPrismProperties(s);
    
    for (ModelState state: states_by_num.values()) {
        appendPrismStateTransitions(s, state);
    }
    
    s.append("endmodule");
    return s.toString();
}

private void appendPrismProperties(StringBuilder s) {
    if (!props.isEmpty()) {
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
}

private void appendPrismStateTransitions(StringBuilder s, ModelState state) {
    int num = state.getNum();
    Set<Integer> edges = model_edges.get(num);
    
    if (edges != null) {
        s.append("[] state = ").append(num).append(" -> ");
        boolean initialedge = true;
        
        for (int to: edges) {
            if (!initialedge) {
                s.append(" + ");
            } else {
                initialedge = false;
            }
            
            s.append(printEdge(num, to, output));
            appendPrismPropertyUpdates(s, to);
        }
        s.append(";\n");
    }
}

private void appendPrismPropertyUpdates(StringBuilder s, int toStateNum) {
    ModelState toState = states_by_num.get(toStateNum);
    for (Proposition p: props) {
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
    HashMap<Proposition, String> propStringHash = new HashMap<>();
    
    appendPromelaPropertyDeclarations(s, propStringHash);
    appendPromelaProcessDefinition(s, propStringHash);
    
    return s.toString();
}

private void appendPromelaPropertyDeclarations(StringBuilder s, HashMap<Proposition, String> propStringHash) {
    if (!props.isEmpty()) {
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
        s.append("\n\n");
    }
}

private void appendPromelaProcessDefinition(StringBuilder s, HashMap<Proposition, String> propStringHash) {
    s.append("active proctype JPFModel()\n");
    s.append("{\n");
    
    for (ModelState state: states_by_num.values()) {
        appendPromelaState(s, state, propStringHash);
    }
    s.append("}");
}

private void appendPromelaState(StringBuilder s, ModelState state, HashMap<Proposition, String> propStringHash) {
    int num = state.getNum();
    appendPromelaStateLabel(s, num);
    
    s.append(":\n");
    appendPromelaPropertyAssignments(s, state, propStringHash);
    appendPromelaTransitions(s, num);
}

private void appendPromelaStateLabel(StringBuilder s, int stateNum) {
    if (stateNum < 0) {
        s.append("end_state").append(Math.abs(stateNum));
    } else {
        s.append("state").append(stateNum);
    }
}

private void appendPromelaPropertyAssignments(StringBuilder s, ModelState state, HashMap<Proposition, String> propStringHash) {
    for (Proposition p: props) {
        String pstring = propStringHash.get(p);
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
        for (int to: edges) {
            appendPromelaGotoStatement(s, to);
        }
        s.append("\tfi;\n");
    } else {
        for (int to: edges) {
            appendPromelaGotoStatement(s, to);
        }
    }
}

private void appendPromelaGotoStatement(StringBuilder s, int targetState) {
    s.append("\t:: goto ");
    if (targetState < 0) {
        s.append("end_state").append(Math.abs(targetState));
    } else {
        s.append("state").append(targetState);
    }
    s.append(";\n");
}

private String generateDefaultModel() {
    StringBuilder s = new StringBuilder();
    s.append("MODEL PRODUCED BY AJPF\n");
    s.append("Model States:\n");
    s.append("=============\n\n");
    
    for (ModelState state: states_by_num.values()) {
        s.append(state.toVerboseString()).append("\n");
        appendDefaultModelPropertyValues(s, state);
    }

    s.append("\n");
    s.append("Model Edges:\n");
    s.append("=============\n\n");
    appendDefaultModelEdges(s);
    
    return s.toString();
}

private void appendDefaultModelPropertyValues(StringBuilder s, ModelState state) {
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

private void appendDefaultModelEdges(StringBuilder s) {
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            s.append(printEdge(from, to, output));
        }
    }
}