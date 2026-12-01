public String toString() {
    configureOutputFormat();
    StringBuilder s = new StringBuilder();
    switch (output) {
        case Prism:	
            buildPrismModel(s);
            break;
        
        case Promela:
            buildPromelaModel(s);
            break;
            
        case Default:
            buildDefaultModel(s);
    }
    return s.toString();
}

private void configureOutputFormat() {
    if (config.containsKey("ajpf.target_modelchecker")) {
        String checker = config.getProperty("ajpf.target_modelchecker");
        if ("spin".equals(checker)) {
            output = OutputFormat.Promela;
        } else if ("prism".equals(checker)) {
            output = OutputFormat.Prism;
        }
    }
}

private void buildPrismModel(StringBuilder s) {
    s.append("dtmc\n\n module jpfModel\n");
    s.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    higheststatenum = states_by_num.size() - 1;

    appendPrismPropositionDeclarations(s);
    
    for (ModelState state: states_by_num.values()) {
        appendPrismStateEdges(s, state);
    }
    s.append("endmodule");
}

private void appendPrismPropositionDeclarations(StringBuilder s) {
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

private void appendPrismStateEdges(StringBuilder s, ModelState state) {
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
            appendPropositionTransitions(s, to);
        }
        s.append(";\n");
    }
}

private void appendPropositionTransitions(StringBuilder s, int to) {
    for (Proposition p: props) {
        ModelState tostate = states_by_num.get(to);
        String pstring = convertPropForSpin(p.toString());
        if (tostate.getProps().contains(p)) {
            s.append(" & (").append(pstring).append("'= true)");
        } else {
            s.append(" & (").append(pstring).append("'= false)");
        }
    }
}

private void buildPromelaModel(StringBuilder s) {
    HashMap<Proposition, String> propstringhash = buildPropositionHashMap(s);
    
    s.append("active proctype JPFModel()\n{\n");
    
    for (ModelState state: states_by_num.values()) {
        appendPromelaState(s, state, propstringhash);
    }
    s.append("}");
}

private HashMap<Proposition, String> buildPropositionHashMap(StringBuilder s) {
    HashMap<Proposition, String> propstringhash = new HashMap<>();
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
            propstringhash.put(p, pstring);
        }
        s.append("\n\n");
    }
    return propstringhash;
}

private void appendPromelaState(StringBuilder s, ModelState state, 
                               HashMap<Proposition, String> propstringhash) {
    int num = state.getNum();
    appendStateLabel(s, num);
    s.append(":\n");
    appendPropositionAssignments(s, state, propstringhash);
    appendStateTransitions(s, num);
}

private void appendStateLabel(StringBuilder s, int num) {
    if (num < 0) {
        s.append("end_state").append(Math.abs(num));
    } else {
        s.append("state").append(num);
    }
}

private void appendPropositionAssignments(StringBuilder s, ModelState state, 
                                        HashMap<Proposition, String> propstringhash) {
    for (Proposition p: props) {
        String pstring = propstringhash.get(p);
        s.append("\t").append(pstring).append(" = ");
        if (state.getProps().contains(p)) {
            s.append("true;\n");
        } else {
            s.append("false;\n");
        }
    }
}

private void appendStateTransitions(StringBuilder s, int num) {
    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        if (edges.size() > 1) {
            s.append("\tif\n");
            for (int to: edges) {
                s.append("\t:: goto ");
                appendTargetState(s, to);
                s.append(";\n");
            }
            s.append("\tfi;\n");
        } else {
            for (int to: edges) {
                s.append("\tgoto ");
                appendTargetState(s, to);
                s.append(";\n");
            }
        }
    } else {
        s.append("\tprintf(\"end state\\n\");\n");
    }
}

private void appendTargetState(StringBuilder s, int to) {
    if (to < 0) {
        s.append("end_state").append(Math.abs(to));
    } else {
        s.append("state").append(to);
    }
}

private void buildDefaultModel(StringBuilder s) {
    s.append("MODEL PRODUCED BY AJPF\n");
    s.append("Model States:\n");
    s.append("=============\n\n");
    
    appendDefaultStates(s);
    
    s.append("\n");
    s.append("Model Edges:\n");
    s.append("=============\n\n");
    appendDefaultEdges(s);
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