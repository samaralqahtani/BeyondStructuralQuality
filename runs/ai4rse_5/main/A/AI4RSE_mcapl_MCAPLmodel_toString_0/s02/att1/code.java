@Override
public String toString() {
    configureOutputFormat();

    switch (output) {
        case Prism:
            return buildPrismModel();
        case Promela:
            return buildPromelaModel();
        case Default:
        default:
            return buildDefaultModel();
    }
}

private void configureOutputFormat() {
    String targetModelChecker = config.getProperty("ajpf.target_modelchecker");

    if ("spin".equals(targetModelChecker)) {
        output = OutputFormat.Promela;
    } else if ("prism".equals(targetModelChecker)) {
        output = OutputFormat.Prism;
    }
}

private String buildPrismModel() {
    StringBuilder model = new StringBuilder("dtmc\n\n module jpfModel\n");

    higheststatenum = states_by_num.size() - 1;
    model.append("state : [0 ..")
         .append(higheststatenum)
         .append("] init 0;\n");

    appendPrismPropositionDeclarations(model);

    for (ModelState state : states_by_num.values()) {
        appendPrismTransitions(model, state);
    }

    return model.append("endmodule").toString();
}

private void appendPrismPropositionDeclarations(StringBuilder model) {
    if (props.isEmpty()) {
        return;
    }

    ModelState initialState = states_by_num.get(0);
    for (Proposition proposition : props) {
        model.append(convertPropForSpin(proposition.toString()))
             .append(": bool init ")
             .append(initialState.getProps().contains(proposition))
             .append(";\n");
    }
}

private void appendPrismTransitions(StringBuilder model, ModelState state) {
    int from = state.getNum();
    Set<Integer> edges = model_edges.get(from);

    if (edges == null) {
        return;
    }

    model.append("[] state = ").append(from).append(" -> ");

    boolean firstEdge = true;
    for (int to : edges) {
        if (!firstEdge) {
            model.append(" + ");
        }
        firstEdge = false;

        model.append(printEdge(from, to, output));
        appendPrismPropositionUpdates(model, states_by_num.get(to));
    }

    model.append(";\n");
}

private void appendPrismPropositionUpdates(
        StringBuilder model, ModelState destinationState) {
    for (Proposition proposition : props) {
        String propositionName = convertPropForSpin(proposition.toString());
        boolean value = destinationState.getProps().contains(proposition);

        model.append(" & (")
             .append(propositionName)
             .append("'= ")
             .append(value)
             .append(')');
    }
}

private String buildPromelaModel() {
    StringBuilder model = new StringBuilder();
    HashMap<Proposition, String> propositionNames =
            createPromelaPropositionNames();

    appendPromelaPropositionDeclarations(model, propositionNames);
    model.append("active proctype JPFModel()\n{\n");

    for (ModelState state : states_by_num.values()) {
        appendPromelaState(model, state, propositionNames);
    }

    return model.append('}').toString();
}

private HashMap<Proposition, String> createPromelaPropositionNames() {
    HashMap<Proposition, String> propositionNames =
            new HashMap<Proposition, String>();

    for (Proposition proposition : props) {
        propositionNames.put(
                proposition,
                convertPropForSpin(proposition.toString()));
    }

    return propositionNames;
}

private void appendPromelaPropositionDeclarations(
        StringBuilder model,
        HashMap<Proposition, String> propositionNames) {
    if (props.isEmpty()) {
        return;
    }

    model.append("bool ");

    boolean first = true;
    for (Proposition proposition : props) {
        if (!first) {
            model.append(", ");
        }
        first = false;
        model.append(propositionNames.get(proposition));
    }

    model.append("\n\n");
}

private void appendPromelaState(
        StringBuilder model,
        ModelState state,
        HashMap<Proposition, String> propositionNames) {
    int stateNumber = state.getNum();

    model.append(promelaStateLabel(stateNumber)).append(":\n");
    appendPromelaPropositionAssignments(model, state, propositionNames);
    appendPromelaTransitions(model, stateNumber);
}

private void appendPromelaPropositionAssignments(
        StringBuilder model,
        ModelState state,
        HashMap<Proposition, String> propositionNames) {
    for (Proposition proposition : props) {
        model.append('\t')
             .append(propositionNames.get(proposition))
             .append(" = ")
             .append(state.getProps().contains(proposition))
             .append(";\n");
    }
}

private void appendPromelaTransitions(StringBuilder model, int from) {
    Set<Integer> edges = model_edges.get(from);

    if (edges == null) {
        model.append("\tprintf(\"end state\\n\");\n");
        return;
    }

    if (edges.size() > 1) {
        model.append("\tif\n");
        for (int to : edges) {
            model.append("\t:: goto ")
                 .append(promelaStateLabel(to))
                 .append(";\n");
        }
        model.append("\tfi;\n");
        return;
    }

    for (int to : edges) {
        model.append("\tgoto ")
             .append(promelaStateLabel(to))
             .append(";\n");
    }
}

private String promelaStateLabel(int stateNumber) {
    return stateNumber < 0
            ? "end_state" + Math.abs(stateNumber)
            : "state" + stateNumber;
}

private String buildDefaultModel() {
    StringBuilder model = new StringBuilder();

    model.append("MODEL PRODUCED BY AJPF\n")
         .append("Model States:\n")
         .append("=============\n\n");

    for (ModelState state : states_by_num.values()) {
        appendDefaultState(model, state);
    }

    model.append('\n')
         .append("Model Edges:\n")
         .append("=============\n\n");

    appendDefaultEdges(model);
    return model.toString();
}

private void appendDefaultState(StringBuilder model, ModelState state) {
    model.append(state.toVerboseString()).append('\n');

    for (Proposition proposition : props) {
        model.append('\t')
             .append(proposition)
             .append(" = ")
             .append(state.getProps().contains(proposition))
             .append(";\n");
    }
}

private void appendDefaultEdges(StringBuilder model) {
    for (int from : model_edges.keySet()) {
        for (int to : model_edges.get(from)) {
            model.append(printEdge(from, to, output));
        }
    }
}