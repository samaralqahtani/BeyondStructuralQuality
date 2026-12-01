@Override
public String toString() {
    String target = config.getProperty("ajpf.target_modelchecker");
    if ("spin".equals(target)) {
        output = OutputFormat.Promela;
    } else if ("prism".equals(target)) {
        output = OutputFormat.Prism;
    }

    switch (output) {
        case Prism:
            return renderPrismModel();
        case Promela:
            return renderPromelaModel();
        case Default:
        default:
            return renderDefaultModel();
    }
}

private String renderPrismModel() {
    higheststatenum = states_by_num.size() - 1;

    StringBuilder model = new StringBuilder()
            .append("dtmc\n\n module jpfModel\n")
            .append("state : [0 ..")
            .append(higheststatenum)
            .append("] init 0;\n");

    props.forEach(proposition -> model
            .append(convertPropForSpin(proposition.toString()))
            .append(": bool init ")
            .append(states_by_num.get(0).getProps().contains(proposition))
            .append(";\n"));

    states_by_num.values().forEach(state ->
            java.util.Optional.ofNullable(model_edges.get(state.getNum()))
                    .ifPresent(destinations -> {
                        java.util.StringJoiner transitions =
                                new java.util.StringJoiner(" + ");

                        destinations.forEach(destination -> {
                            StringBuilder transition = new StringBuilder(
                                    printEdge(
                                            state.getNum(),
                                            destination,
                                            OutputFormat.Prism));

                            ModelState destinationState =
                                    states_by_num.get(destination);

                            props.forEach(proposition -> transition
                                    .append(" & (")
                                    .append(convertPropForSpin(
                                            proposition.toString()))
                                    .append("'= ")
                                    .append(destinationState.getProps()
                                            .contains(proposition))
                                    .append(')'));

                            transitions.add(transition);
                        });

                        model.append("[] state = ")
                                .append(state.getNum())
                                .append(" -> ")
                                .append(transitions)
                                .append(";\n");
                    }));

    return model.append("endmodule").toString();
}

private String renderPromelaModel() {
    StringBuilder model = new StringBuilder();
    java.util.Map<Proposition, String> propositionNames =
            new java.util.HashMap<>();

    props.forEach(proposition -> propositionNames.put(
            proposition,
            convertPropForSpin(proposition.toString())));

    if (!propositionNames.isEmpty()) {
        model.append("bool ")
                .append(String.join(", ", propositionNames.values()))
                .append("\n\n");
    }

    java.util.function.IntFunction<String> stateLabel = stateNumber ->
            stateNumber < 0
                    ? "end_state" + Math.abs(stateNumber)
                    : "state" + stateNumber;

    model.append("active proctype JPFModel()\n")
            .append("{\n");

    states_by_num.values().forEach(state -> {
        model.append(stateLabel.apply(state.getNum())).append(":\n");

        props.forEach(proposition -> model
                .append('\t')
                .append(propositionNames.get(proposition))
                .append(" = ")
                .append(state.getProps().contains(proposition))
                .append(";\n"));

        java.util.Set<Integer> destinations =
                model_edges.get(state.getNum());

        if (destinations == null) {
            model.append("\tprintf(\"end state\\n\");\n");
        } else if (destinations.size() > 1) {
            model.append("\tif\n");
            destinations.forEach(destination -> model
                    .append("\t:: goto ")
                    .append(stateLabel.apply(destination))
                    .append(";\n"));
            model.append("\tfi;\n");
        } else {
            destinations.forEach(destination -> model
                    .append("\tgoto ")
                    .append(stateLabel.apply(destination))
                    .append(";\n"));
        }
    });

    return model.append('}').toString();
}

private String renderDefaultModel() {
    StringBuilder model = new StringBuilder()
            .append("MODEL PRODUCED BY AJPF\n")
            .append("Model States:\n")
            .append("=============\n\n");

    states_by_num.values().forEach(state -> {
        model.append(state.toVerboseString()).append('\n');

        props.forEach(proposition -> model
                .append('\t')
                .append(proposition)
                .append(" = ")
                .append(state.getProps().contains(proposition))
                .append(";\n"));
    });

    model.append('\n')
            .append("Model Edges:\n")
            .append("=============\n\n");

    model_edges.forEach((from, destinations) ->
            destinations.forEach(destination ->
                    model.append(printEdge(
                            from,
                            destination,
                            OutputFormat.Default))));

    return model.toString();
}