public String toString() {
    configureOutputFormat();
    return generateModelString();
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
    sb.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
    higheststatenum = states_by_num.size() - 1;

    if (!props.isEmpty()) {
        appendPrismPropositions(sb);
    }

    appendPrismEdges(sb);
    sb.append("endmodule");
    return sb.toString();
}

private void appendPrismPropositions(StringBuilder sb) {
    ModelState init = states_by_num.get(0);
    for (Proposition p : props) {
        String pstring = convertPropForSpin(p.toString());
        if (init.getProps().contains(p)) {
            sb.append(pstring).append(": bool init true;\n");
        } else {
            sb.append(pstring).append(": bool init false;\n");
        }
    }
}

private void appendPrismEdges(StringBuilder sb) {
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        Set<Integer> edges = model_edges.get(num);
        if (edges != null) {
            sb.append("[] state = ").append(num).append(" -> ");
            boolean isFirstEdge = true;
            for (int to : edges) {
                if (!isFirstEdge) {
                    sb.append(" + ");
                } else {
                    isFirstEdge = false;
                }
                sb.append(printEdge(num, to, output));
                appendPrismPropositionTransitions(sb, to);
            }
            sb.append(";\n");
        }
    }
}

private void appendPrismPropositionTransitions(StringBuilder sb, int to) {
    ModelState toState = states_by_num.get(to);
    for (Proposition p : props) {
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
    HashMap<Proposition, String> propStringHash = buildPropositionStringMap(sb);
    
    sb.append("active proctype JPFModel()\n{\n");
    appendPromelaStates(sb, propStringHash);
    sb.append("}");
    return sb.toString();
}

private HashMap<Proposition, String> buildPropositionStringMap(StringBuilder sb) {
    HashMap<Proposition, String> propStringHash = new HashMap<>();
    if (!props.isEmpty()) {
        sb.append("bool ");
        int i = 1;
        for (Proposition p : props) {
            String pstring = convertPropForSpin(p.toString());
            sb.append(pstring);
            if (i < props.size()) {
                sb.append(", ");
                i++;
            }
            propStringHash.put(p, pstring);
        }
        sb.append("\n\n");
    }
    return propStringHash;
}

private void appendPromelaStates(StringBuilder sb, HashMap<Proposition, String> propStringHash) {
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        appendPromelaStateLabel(sb, num);
        sb.append(":\n");
        appendPromelaPropositionAssignments(sb, state, propStringHash);
        appendPromelaStateTransitions(sb, num);
    }
}

private void appendPromelaStateLabel(StringBuilder sb, int num) {
    if (num < 0) {
        sb.append("end_state").append(Math.abs(num));
    } else {
        sb.append("state").append(num);
    }
}

private void appendPromelaPropositionAssignments(StringBuilder sb, ModelState state, 
                                                 HashMap<Proposition, String> propStringHash) {
    for (Proposition p : props) {
        String pstring = propStringHash.get(p);
        sb.append("\t").append(pstring).append(" = ");
        if (state.getProps().contains(p)) {
            sb.append("true;\n");
        } else {
            sb.append("false;\n");
        }
    }
}

private void appendPromelaStateTransitions(StringBuilder sb, int num) {
    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        if (edges.size() > 1) {
            sb.append("\tif\n");
            for (int to : edges) {
                appendPromelaGotoStatement(sb, to);
            }
            sb.append("\tfi;\n");
        } else {
            for (int to : edges) {
                appendPromelaGotoStatement(sb, to);
            }
        }
    } else {
        sb.append("\tprintf(\"end state\\n\");\n");
    }
}

private void appendPromelaGotoStatement(StringBuilder sb, int to) {
    if (to < 0) {
        sb.append("\t:: goto end_state").append(Math.abs(to)).append(";\n");
    } else {
        sb.append("\t:: goto state").append(to).append(";\n");
    }
}

private String generateDefaultModel() {
    StringBuilder sb = new StringBuilder();
    sb.append("MODEL PRODUCED BY AJPF\n");
    sb.append("Model States:\n");
    sb.append("=============\n\n");

    appendDefaultStates(sb);
    sb.append("\nModel Edges:\n");
    sb.append("=============\n\n");
    appendDefaultEdges(sb);
    
    return sb.toString();
}

private void appendDefaultStates(StringBuilder sb) {
    for (ModelState state : states_by_num.values()) {
        sb.append(state.toVerboseString()).append("\n");
        appendDefaultPropositionValues(sb, state);
    }
}

private void appendDefaultPropositionValues(StringBuilder sb, ModelState state) {
    for (Proposition p : props) {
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
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            sb.append(printEdge(from, to, output));
        }
    }
}