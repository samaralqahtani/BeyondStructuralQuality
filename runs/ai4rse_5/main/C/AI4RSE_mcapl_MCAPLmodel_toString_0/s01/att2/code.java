@Override
public String toString() {
    updateOutputFormatFromConfig();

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

private void updateOutputFormatFromConfig() {
    if (config == null || !config.containsKey("ajpf.target_modelchecker")) {
        return;
    }

    String target = config.getProperty("ajpf.target_modelchecker");
    if ("spin".equals(target)) {
        output = OutputFormat.Promela;
    } else if ("prism".equals(target)) {
        output = OutputFormat.Prism;
    }
}

private String buildPrismModel() {
    higheststatenum = states_by_num.size() - 1;

    StringBuilder model = new StringBuilder()
            .append("dtmc\n\n module jpfModel\n")
            .append("state : [0 ..")
            .append(higheststatenum)
            .append("] init 0;\n");

    appendPrismProperties(model);
    states_by_num.values().forEach(state -> appendPrismTransitions(model, state));

    return model.append("endmodule").toString();
}

private void appendPrismProperties(StringBuilder model) {
    if (props.isEmpty()) {
        return;
    }

    ModelState initialState = states_by_num.get(0);
    props.forEach(proposition -> model
            .append(propertyName(proposition))
            .append(": bool init ")
            .append(initialState.getProps().contains(proposition))
            .append(";\n"));
}

private void appendPrismTransitions(StringBuilder model, ModelState state) {
    int source = state.getNum();
    Set<Integer> destinations = model_edges.get(source);
    if (destinations == null) {
        return;
    }

    java.util.StringJoiner transitions = new java.util.StringJoiner(" + ");
    destinations.forEach(destination ->
            transitions.add(createPrismTransition(source, destination)));

    model.append("[] state = ")
         .append(source)
         .append(" -> ")
         .append(transitions)
         .append(";\n");
}

private String createPrismTransition(int source, int destination) {
    StringBuilder transition = new StringBuilder(
            printEdge(source, destination, OutputFormat.Prism));
    ModelState destinationState = states_by_num.get(destination);

    props.forEach(proposition -> transition
            .append(" & (")
            .append(propertyName(proposition))
            .append("'= ")
            .append(destinationState.getProps().contains(proposition))
            .append(')'));

    return transition.toString();
}

private String buildPromelaModel() {
    StringBuilder model = new StringBuilder();

    appendPromelaPropertyDeclarations(model);
    model.append("active proctype JPFModel()\n")
         .append("{\n");

    states_by_num.values().forEach(state -> appendPromelaState(model, state));

    return model.append('}').toString();
}

private void appendPromelaPropertyDeclarations(StringBuilder model) {
    if (props.isEmpty()) {
        return;
    }

    java.util.StringJoiner declarations = new java.util.StringJoiner(", ");
    props.forEach(proposition -> declarations.add(propertyName(proposition)));

    model.append("bool ")
         .append(declarations)
         .append("\n\n");
}

private void appendPromelaState(StringBuilder model, ModelState state) {
    model.append(promelaStateLabel(state.getNum()))
         .append(":\n");

    appendPromelaPropertyAssignments(model, state);
    appendPromelaTransitions(model, state.getNum());
}

private void appendPromelaPropertyAssignments(
        StringBuilder model, ModelState state) {
    props.forEach(proposition -> model
            .append('\t')
            .append(propertyName(proposition))
            .append(" = ")
            .append(state.getProps().contains(proposition))
            .append(";\n"));
}

private void appendPromelaTransitions(StringBuilder model, int source) {
    Set<Integer> destinations = model_edges.get(source);
    if (destinations == null) {
        model.append("\tprintf(\"end state\\n\");\n");
        return;
    }

    if (destinations.size() > 1) {
        appendPromelaChoice(model, destinations);
        return;
    }

    destinations.forEach(destination -> model
            .append("\tgoto ")
            .append(promelaStateLabel(destination))
            .append(";\n"));
}

private void appendPromelaChoice(
        StringBuilder model, Set<Integer> destinations) {
    model.append("\tif\n");

    destinations.forEach(destination -> model
            .append("\t:: goto ")
            .append(promelaStateLabel(destination))
            .append(";\n"));

    model.append("\tfi;\n");
}

private String promelaStateLabel(int stateNumber) {
    if (stateNumber < 0) {
        return "end_state" + Math.abs(stateNumber);
    }
    return "state" + stateNumber;
}

private String buildDefaultModel() {
    StringBuilder model = new StringBuilder()
            .append("MODEL PRODUCED BY AJPF\n")
            .append("Model States:\n")
            .append("=============\n\n");

    states_by_num.values().forEach(state -> appendDefaultState(model, state));

    model.append("\n")
         .append("Model Edges:\n")
         .append("=============\n\n");

    model_edges.forEach((source, destinations) ->
            destinations.forEach(destination ->
                    model.append(printEdge(
                            source, destination, OutputFormat.Default))));

    return model.toString();
}

private void appendDefaultState(StringBuilder model, ModelState state) {
    model.append(state.toVerboseString())
         .append('\n');

    props.forEach(proposition -> model
            .append('\t')
            .append(proposition)
            .append(" = ")
            .append(state.getProps().contains(proposition))
            .append(";\n"));
}

private String propertyName(Proposition proposition) {
    return convertPropForSpin(proposition.toString());
}