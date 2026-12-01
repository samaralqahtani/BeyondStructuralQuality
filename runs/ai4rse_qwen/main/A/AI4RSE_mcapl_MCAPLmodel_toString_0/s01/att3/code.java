public String toString() {
    determineOutputFormat();
    return generateOutputBasedOnFormat();
}

private void determineOutputFormat() {
    if (config.containsKey("ajpf.target_modelchecker")) {
        String modelChecker = config.getProperty("ajpf.target_modelchecker");
        if ("spin".equals(modelChecker)) {
            output = OutputFormat.Promela;
        } else if ("prism".equals(modelChecker)) {
            output = OutputFormat.Prism;
        }
    }
}

private String generateOutputBasedOnFormat() {
    switch (output) {
        case Prism:
            return generatePrismOutput();
        case Promela:
            return generatePromelaOutput();
        case Default:
            return generateDefaultOutput();
        default:
            return "";
    }
}

private String generatePrismOutput() {
    StringBuilder s = new StringBuilder();
    s.append("dtmc\n\n module jpfModel\n");
    s.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    higheststatenum = states_by_num.size() - 1;

    if (!props.isEmpty()) {
        appendPrismProperties(s);
    }

    appendPrismTransitions(s);
    s.append("endmodule");
    return s.toString();
}

private void appendPrismProperties(StringBuilder s) {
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
            boolean firstEdge = true;
            
            for (int to : edges) {
                if (!firstEdge) {
                    s.append(" + ");
                } else {
                    firstEdge = false;
                }
                
                s.append(printEdge(num, to, OutputFormat.Prism));
                appendPropertyTransitions(s, to);
            }
            s.append(";\n");
        }
    }
}

private void appendPropertyTransitions(StringBuilder s, int to) {
    ModelState tostate = states_by_num.get(to);
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        if (tostate.getProps().contains(p)) {
            s.append(" & (").append(pstring).append("'= true)");
        } else {
            s.append(" & (").append(pstring).append("'= false)");
        }
    }
}

private String generatePromelaOutput() {
    StringBuilder s = new StringBuilder();
    HashMap<Proposition, String> propstringhash = new HashMap<>();
    
    if (!props.isEmpty()) {
        appendPromelaDeclarations(s, propstringhash);
    }
    
    s.append("active proctype JPFModel()\n{\n");
    appendPromelaStates(s, propstringhash);
    s.append("}");
    return s.toString();
}

private void appendPromelaDeclarations(StringBuilder s, HashMap<Proposition, String> propstringhash) {
    s.append("bool ");
    int i = 1;
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        s.append(pstring);
        if (i < props.size()) {
            s.append(", ");
        }
        i++;
        propstringhash.put(p, pstring);
    }
    s.append("\n\n");
}

private void appendPromelaStates(StringBuilder s, HashMap<Proposition, String> propstringhash) {
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        appendStateLabel(s, num);
        s.append(":\n");
        
        appendPromelaProperties(s, state, propstringhash);
        appendPromelaTransitions(s, num);
    }
}

private void appendStateLabel(StringBuilder s, int num) {
    if (num < 0) {
        s.append("end_state").append(Math.abs(num));
    } else {
        s.append("state").append(num);
    }
}

private void appendPromelaProperties(StringBuilder s, ModelState state, 
                                   HashMap<Proposition, String> propstringhash) {
    for (Proposition p : props) {
        String pstring = propstringhash.get(p);
        s.append("\t").append(pstring).append(" = ");
        if (state.getProps().contains(p)) {
            s.append("true;\n");
        } else {
            s.append("false;\n");
        }
    }
}

private void appendPromelaTransitions(StringBuilder s, int num) {
    Set<Integer> edges = model_edges.get(num);
    if (edges == null) {
        s.append("\tprintf(\"end state\\n\");\n");
        return;
    }
    
    if (edges.size() > 1) {
        s.append("\tif\n");
        for (int to : edges) {
            appendGotoStatement(s, to);
        }
        s.append("\tfi;\n");
    } else {
        for (int to : edges) {
            appendGotoStatement(s, to);
        }
    }
}

private void appendGotoStatement(StringBuilder s, int to) {
    if (to < 0) {
        s.append("\t:: goto end_state").append(Math.abs(to)).append(";\n");
    } else {
        s.append("\t:: goto state").append(to).append(";\n");
    }
}

private String generateDefaultOutput() {
    StringBuilder s = new StringBuilder();
    s.append("MODEL PRODUCED BY AJPF\n");
    s.append("Model States:\n");
    s.append("=============\n\n");
    
    for (ModelState state : states_by_num.values()) {
        s.append(state.toVerboseString()).append("\n");
        appendDefaultProperties(s, state);
    }
    
    s.append("\nModel Edges:\n");
    s.append("=============\n\n");
    appendDefaultEdges(s);
    
    return s.toString();
}

private void appendDefaultProperties(StringBuilder s, ModelState state) {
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
            s.append(printEdge(from, to, OutputFormat.Default));
        }
    }
}