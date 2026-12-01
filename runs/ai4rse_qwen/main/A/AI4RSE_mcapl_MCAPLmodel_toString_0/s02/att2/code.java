public String toString() {
    configureOutputFormat();
    return generateOutput();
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

private String generateOutput() {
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
        s.append(generatePrismProperties());
    }
    
    s.append(generatePrismTransitions());
    s.append("endmodule");
    
    return s.toString();
}

private String generatePrismProperties() {
    StringBuilder s = new StringBuilder();
    ModelState init = states_by_num.get(0);
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        if (init.getProps().contains(p)) {
            s.append(pstring).append(": bool init true;\n");
        } else {
            s.append(pstring).append(": bool init false;\n");
        }
    }
    return s.toString();
}

private String generatePrismTransitions() {
    StringBuilder s = new StringBuilder();
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        Set<Integer> edges = model_edges.get(num);
        if (edges != null) {
            s.append("[] state = ").append(num).append(" -> ");
            s.append(generatePrismEdgeTransitions(num, edges));
            s.append(";\n");
        }
    }
    return s.toString();
}

private String generatePrismEdgeTransitions(int from, Set<Integer> edges) {
    StringBuilder s = new StringBuilder();
    boolean firstEdge = true;
    for (int to : edges) {
        if (!firstEdge) {
            s.append(" + ");
        } else {
            firstEdge = false;
        }
        s.append(printEdge(from, to, output));
        s.append(generatePrismPropertyUpdates(to));
    }
    return s.toString();
}

private String generatePrismPropertyUpdates(int to) {
    StringBuilder s = new StringBuilder();
    for (Proposition p : props) {
        ModelState tostate = states_by_num.get(to);
        String pstring = convertPropForSpin(p.toString());
        if (tostate.getProps().contains(p)) {
            s.append(" & (").append(pstring).append("'= true)");
        } else {
            s.append(" & (").append(pstring).append("'= false)");
        }
    }
    return s.toString();
}

private String generatePromelaOutput() {
    StringBuilder s = new StringBuilder();
    
    if (!props.isEmpty()) {
        s.append(generatePromelaPropertyDeclarations());
    }
    
    s.append("active proctype JPFModel()\n{\n");
    s.append(generatePromelaStates());
    s.append("}");
    
    return s.toString();
}

private String generatePromelaPropertyDeclarations() {
    StringBuilder s = new StringBuilder();
    s.append("bool ");
    
    int i = 1;
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        s.append(pstring);
        if (i < props.size()) {
            s.append(", ");
            i++;
        }
    }
    s.append("\n\n");
    return s.toString();
}

private String generatePromelaStates() {
    StringBuilder s = new StringBuilder();
    for (ModelState state : states_by_num.values()) {
        s.append(generatePromelaState(state));
    }
    return s.toString();
}

private String generatePromelaState(ModelState state) {
    StringBuilder s = new StringBuilder();
    int num = state.getNum();
    String stateLabel = (num < 0) ? "end_state" + Math.abs(num) : "state" + num;
    s.append(stateLabel).append(":\n");
    
    s.append(generatePromelaStateProperties(state));
    s.append(generatePromelaStateTransitions(state));
    
    return s.toString();
}

private String generatePromelaStateProperties(ModelState state) {
    StringBuilder s = new StringBuilder();
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        s.append("\t").append(pstring).append(" = ");
        if (state.getProps().contains(p)) {
            s.append("true;\n");
        } else {
            s.append("false;\n");
        }
    }
    return s.toString();
}

private String generatePromelaStateTransitions(ModelState state) {
    StringBuilder s = new StringBuilder();
    int num = state.getNum();
    Set<Integer> edges = model_edges.get(num);
    
    if (edges != null) {
        if (edges.size() > 1) {
            s.append("\tif\n");
            for (int to : edges) {
                String targetLabel = (to < 0) ? "end_state" + Math.abs(to) : "state" + to;
                s.append("\t:: goto ").append(targetLabel).append(";\n");
            }
            s.append("\tfi;\n");
        } else {
            for (int to : edges) {
                String targetLabel = (to < 0) ? "end_state" + Math.abs(to) : "state" + to;
                s.append("\tgoto ").append(targetLabel).append(";\n");
            }
        }
    } else {
        s.append("\tprintf(\"end state\\n\");\n");
    }
    
    return s.toString();
}

private String generateDefaultOutput() {
    StringBuilder s = new StringBuilder();
    s.append("MODEL PRODUCED BY AJPF\n");
    s.append("Model States:\n");
    s.append("=============\n\n");
    
    for (ModelState state : states_by_num.values()) {
        s.append(state.toVerboseString()).append("\n");
        s.append(generateDefaultStateProperties(state));
    }
    
    s.append("\nModel Edges:\n");
    s.append("=============\n\n");
    
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            s.append(printEdge(from, to, output));
        }
    }
    
    return s.toString();
}

private String generateDefaultStateProperties(ModelState state) {
    StringBuilder s = new StringBuilder();
    for (Proposition p : props) {
        String pstring = p.toString();
        s.append("\t").append(pstring).append(" = ");
        if (state.getProps().contains(p)) {
            s.append("true;\n");
        } else {
            s.append("false;\n");
        }
    }
    return s.toString();
}