@Override
public String toString() {
    configureOutputFormat();

    switch (output) {
        case Prism:
            return renderPrismModel();
        case Promela:
            return renderPromelaModel();
        case Default:
            return renderDefaultModel();
        default:
            return "";
    }
}

private void configureOutputFormat() {
    if (!config.containsKey("ajpf.target_modelchecker")) {
        return;
    }

    String target = config.getProperty("ajpf.target_modelchecker");
    if ("spin".equals(target)) {
        output = OutputFormat.Promela;
    } else if ("prism".equals(target)) {
        output = OutputFormat.Prism;
    }
}

private String renderPrismModel() {
    higheststatenum = states_by_num.size() - 1;

    return new StringBuilder("dtmc\n\n module jpfModel\n")
            .append("state : [0 ..")
            .append(higheststatenum)
            .append("] init 0;\n")
            .append(renderPrismPropositionDeclarations())
            .append(states_by_num.values().stream()
                    .map(this::renderPrismTransitions)
                    .collect(java.util.stream.Collectors.joining()))
            .append("endmodule")
            .toString();
}

private String renderPrismPropositionDeclarations() {
    ModelState initialState = states_by_num.get(0);

    return props.stream()
            .map(proposition -> renderPrismPropositionDeclaration(
                    proposition, initialState))
            .collect(java.util.stream.Collectors.joining());
}

private String renderPrismPropositionDeclaration(
        Proposition proposition, ModelState initialState) {
    return convertPropForSpin(proposition.toString())
            + ": bool init "
            + initialState.getProps().contains(proposition)
            + ";\n";
}

private String renderPrismTransitions(ModelState state) {
    int from = state.getNum();
    java.util.Set<Integer> destinations = model_edges.get(from);

    if (destinations == null) {
        return "";
    }

    String transitions = destinations.stream()
            .map(to -> renderPrismTransition(from, to))
            .collect(java.util.stream.Collectors.joining(" + "));

    return "[] state = " + from + " -> " + transitions + ";\n";
}

private String renderPrismTransition(int from, int to) {
    return printEdge(from, to, output)
            + renderPrismPropositionUpdates(states_by_num.get(to));
}

private String renderPrismPropositionUpdates(ModelState destination) {
    return props.stream()
            .map(proposition -> renderPrismPropositionUpdate(
                    proposition, destination))
            .collect(java.util.stream.Collectors.joining());
}

private String renderPrismPropositionUpdate(
        Proposition proposition, ModelState destination) {
    return " & ("
            + convertPropForSpin(proposition.toString())
            + "'= "
            + destination.getProps().contains(proposition)
            + ")";
}

private String renderPromelaModel() {
    java.util.Map<Proposition, String> propositionNames =
            createPropositionNames();

    return new StringBuilder()
            .append(renderPromelaPropositionDeclarations(propositionNames))
            .append("active proctype JPFModel()\n")
            .append("{\n")
            .append(states_by_num.values().stream()
                    .map(state -> renderPromelaState(state, propositionNames))
                    .collect(java.util.stream.Collectors.joining()))
            .append('}')
            .toString();
}

private java.util.Map<Proposition, String> createPropositionNames() {
    return props.stream().collect(java.util.stream.Collectors.toMap(
            proposition -> proposition,
            proposition -> convertPropForSpin(proposition.toString()),
            (existing, replacement) -> replacement,
            java.util.HashMap::new));
}

private String renderPromelaPropositionDeclarations(
        java.util.Map<Proposition, String> propositionNames) {
    if (props.isEmpty()) {
        return "";
    }

    return props.stream()
            .map(propositionNames::get)
            .collect(java.util.stream.Collectors.joining(
                    ", ", "bool ", "\n\n"));
}

private String renderPromelaState(
        ModelState state,
        java.util.Map<Proposition, String> propositionNames) {
    return new StringBuilder()
            .append(promelaStateLabel(state.getNum()))
            .append(":\n")
            .append(renderPromelaAssignments(state, propositionNames))
            .append(renderPromelaTransitions(state.getNum()))
            .toString();
}

private String renderPromelaAssignments(
        ModelState state,
        java.util.Map<Proposition, String> propositionNames) {
    return props.stream()
            .map(proposition -> "\t"
                    + propositionNames.get(proposition)
                    + " = "
                    + state.getProps().contains(proposition)
                    + ";\n")
            .collect(java.util.stream.Collectors.joining());
}

private String renderPromelaTransitions(int from) {
    java.util.Set<Integer> destinations = model_edges.get(from);

    if (destinations == null) {
        return "\tprintf(\"end state\\n\");\n";
    }

    if (destinations.size() > 1) {
        return destinations.stream()
                .map(to -> "\t:: goto " + promelaStateLabel(to) + ";\n")
                .collect(java.util.stream.Collectors.joining(
                        "", "\tif\n", "\tfi;\n"));
    }

    return destinations.stream()
            .map(to -> "\tgoto " + promelaStateLabel(to) + ";\n")
            .collect(java.util.stream.Collectors.joining());
}

private String promelaStateLabel(int stateNumber) {
    return stateNumber < 0
            ? "end_state" + Math.abs(stateNumber)
            : "state" + stateNumber;
}

private String renderDefaultModel() {
    return new StringBuilder()
            .append("MODEL PRODUCED BY AJPF\n")
            .append("Model States:\n")
            .append("=============\n\n")
            .append(states_by_num.values().stream()
                    .map(this::renderDefaultState)
                    .collect(java.util.stream.Collectors.joining()))
            .append('\n')
            .append("Model Edges:\n")
            .append("=============\n\n")
            .append(renderDefaultEdges())
            .toString();
}

private String renderDefaultState(ModelState state) {
    return new StringBuilder()
            .append(state.toVerboseString())
            .append('\n')
            .append(props.stream()
                    .map(proposition -> renderDefaultProposition(
                            state, proposition))
                    .collect(java.util.stream.Collectors.joining()))
            .toString();
}

private String renderDefaultProposition(
        ModelState state, Proposition proposition) {
    return "\t"
            + proposition
            + " = "
            + state.getProps().contains(proposition)
            + ";\n";
}

private String renderDefaultEdges() {
    return model_edges.entrySet().stream()
            .flatMap(entry -> entry.getValue().stream()
                    .map(to -> printEdge(entry.getKey(), to, output)))
            .collect(java.util.stream.Collectors.joining());
}