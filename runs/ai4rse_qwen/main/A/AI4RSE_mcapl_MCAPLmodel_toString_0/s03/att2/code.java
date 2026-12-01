public String toString() {
    determineOutputFormat();
    return generateOutputString();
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

private String generateOutputString() {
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
    StringBuilder sb = new StringBuilder();
    sb.append("dtmc\n\n module jpfModel\n");
    
    sb.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    higheststatenum = states_by_num.size() - 1;

    if (!props.isEmpty()) {
        appendPrismProperties(sb);
    }
    
    appendPrismTransitions(sb);
    
    sb.append("endmodule");
    return sb.toString();
}

private void appendPrismProperties(StringBuilder sb) {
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
        
        if (edges != null && !edges.isEmpty()) {
            sb.append("[] state = ").append(num).append(" -> ");
            appendPrismTransitionEdges(sb, num, edges);
            sb.append(";\n");
        }
    }
}

private void appendPrismTransitionEdges(StringBuilder sb, int fromState, Set<Integer> edges) {
    boolean firstEdge = true;
    for (int toState: edges) {
        if (!firstEdge) {
            sb.append(" + ");
        } else {
            firstEdge = false;
        }
        
        sb.append(printEdge(fromState, toState, output));
        appendPrismPropertyTransitions(sb, toState);
    }
}

private void appendPrismPropertyTransitions(StringBuilder sb, int toState) {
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

private String generatePromelaOutput() {
    StringBuilder sb = new StringBuilder();
    
    HashMap<Proposition, String> propstringhash = new HashMap<>();
    if (!props.isEmpty()) {
        appendPromelaPropertyDeclarations(sb, propstringhash);
    }
                    
    sb.append("active proctype JPFModel()\n{\n");
    appendPromelaStatesAndTransitions(sb, propstringhash);
    sb.append("}");
    
    return sb.toString();
}

private void appendPromelaPropertyDeclarations(StringBuilder sb, HashMap<Proposition, String> propstringhash) {
    sb.append("bool ");
    int i = 1;
    for (Proposition p: props) {
        String pstring = convertPropForSpin(p.toString());
        sb.append(pstring);
        if (i < props.size()) {
            sb.append(", ");
            i++;
        }
        propstringhash.put(p, pstring);
    }
    sb.append("\n\n");
}

private void appendPromelaStatesAndTransitions(StringBuilder sb, HashMap<Proposition, String> propstringhash) {
    for (ModelState state: states_by_num.values()) {
        int num = state.getNum();
        String stateLabel = getStateLabel(num);
        sb.append(stateLabel).append(":\n");
        
        appendPromelaStateProperties(sb, state, propstringhash);
        appendPromelaTransitions(sb, num);
    }
}

private String getStateLabel(int num) {
    return (num < 0) ? "end_state" + Math.abs(num) : "state" + num;
}

private void appendPromelaStateProperties(StringBuilder sb, ModelState state, HashMap<Proposition, String> propstringhash) {
    for (Proposition p: props) {
        String pstring = propstringhash.get(p);
        sb.append("\t").append(pstring).append(" = ");
        if (state.getProps().contains(p)) {
            sb.append("true;\n");
        } else {
            sb.append("false;\n");
        }
    }
}

private void appendPromelaTransitions(StringBuilder sb, int stateNum) {
    Set<Integer> edges = model_edges.get(stateNum);
    if (edges != null) {
        if (edges.size() > 1) {
            sb.append("\tif\n");
            appendMultiplePromelaTransitions(sb, edges);
            sb.append("\tfi;\n");
        } else {
            appendSinglePromelaTransition(sb, edges);
        }
    } else {
        sb.append("\tprintf(\"end state\\n\");\n");
    }
}

private void appendMultiplePromelaTransitions(StringBuilder sb, Set<Integer> edges) {
    for (int to: edges) {
        String targetLabel = getStateLabel(to);
        sb.append("\t:: goto ").append(targetLabel).append(";\n");
    }
}

private void appendSinglePromelaTransition(StringBuilder sb, Set<Integer> edges) {
    for (int to: edges) {
        String targetLabel = getStateLabel(to);
        sb.append("\tgoto ").append(targetLabel).append(";\n");
    }
}

private String generateDefaultOutput() {
    StringBuilder sb = new StringBuilder();
    sb.append("MODEL PRODUCED BY AJPF\n");
    sb.append("Model States:\n");
    sb.append("=============\n\n");
    
    appendDefaultStates(sb);
    appendDefaultEdges(sb);
    
    return sb.toString();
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
    sb.append("\nModel Edges:\n");
    sb.append("=============\n\n");
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            sb.append(printEdge(from, to, output));
        }
    }
}