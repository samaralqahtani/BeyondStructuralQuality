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

    appendPrismEdges(sb);
    sb.append("endmodule");
    return sb.toString();
}

private void appendPrismEdges(StringBuilder sb) {
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        Set<Integer> edges = model_edges.get(num);
        if (edges != null) {
            sb.append("[] state = ").append(num).append(" -> ");
            boolean initialedge = true;
            for (int to : edges) {
                if (!initialedge) {
                    sb.append(" + ");
                } else {
                    initialedge = false;
                }
                sb.append(printEdge(num, to, output));
                appendPropositionTransitions(sb, to);
            }
            sb.append(";\n");
        }
    }
}

private void appendPropositionTransitions(StringBuilder sb, int to) {
    for (Proposition p : props) {
        ModelState tostate = states_by_num.get(to);
        String pstring = convertPropForSpin(p.toString());
        if (tostate.getProps().contains(p)) {
            sb.append(" & (").append(pstring).append("'= true)");
        } else {
            sb.append(" & (").append(pstring).append("'= false)");
        }
    }
}

private String generatePromelaModel() {
    StringBuilder sb = new StringBuilder();
    HashMap<Proposition, String> propstringhash = new HashMap<>();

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
            propstringhash.put(p, pstring);
        }
        sb.append("\n\n");
    }

    sb.append("active proctype JPFModel()\n{\n");
    appendPromelaStates(sb, propstringhash);
    sb.append("}");
    return sb.toString();
}

private void appendPromelaStates(StringBuilder sb, HashMap<Proposition, String> propstringhash) {
    for (ModelState state : states_by_num.values()) {
        int num = state.getNum();
        appendStateLabel(sb, num);
        sb.append(":\n");

        for (Proposition p : props) {
            String pstring = propstringhash.get(p);
            sb.append("\t").append(pstring).append(" = ");
            if (state.getProps().contains(p)) {
                sb.append("true;\n");
            } else {
                sb.append("false;\n");
            }
        }

        appendStateTransitions(sb, num);
    }
}

private void appendStateLabel(StringBuilder sb, int num) {
    if (num < 0) {
        sb.append("end_state").append(Math.abs(num));
    } else {
        sb.append("state").append(num);
    }
}

private void appendStateTransitions(StringBuilder sb, int num) {
    Set<Integer> edges = model_edges.get(num);
    if (edges != null) {
        if (edges.size() > 1) {
            sb.append("\tif\n");
            for (int to : edges) {
                appendGotoStatement(sb, to);
            }
            sb.append("\tfi;\n");
        } else {
            for (int to : edges) {
                appendGotoStatement(sb, to);
            }
        }
    } else {
        sb.append("\tprintf(\"end state\\n\");\n");
    }
}

private void appendGotoStatement(StringBuilder sb, int to) {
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

    for (ModelState state : states_by_num.values()) {
        sb.append(state.toVerboseString()).append("\n");
        appendPropositionValues(sb, state);
    }

    sb.append("\nModel Edges:\n");
    sb.append("=============\n\n");
    appendDefaultEdges(sb);
    
    return sb.toString();
}

private void appendPropositionValues(StringBuilder sb, ModelState state) {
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