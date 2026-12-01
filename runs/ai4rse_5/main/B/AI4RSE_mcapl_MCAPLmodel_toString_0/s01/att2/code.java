@Override
public String toString() {
    applyConfiguredOutputFormat();

    switch (output) {
        case Prism:
            return renderPrismModel();
        case Promela:
            return renderPromelaModel();
        case Default:
            return renderDefaultModel();
        default:
            throw new IllegalStateException("Unsupported output format: " + output);
    }
}

private void applyConfiguredOutputFormat() {
    Map<String, OutputFormat> formats = new HashMap<>();
    formats.put("spin", OutputFormat.Promela);
    formats.put("prism", OutputFormat.Prism);

    output = formats.getOrDefault(
        config.getProperty("ajpf.target_modelchecker"),
        output
    );
}

private String renderPrismModel() {
    higheststatenum = states_by_num.size() - 1;

    return new StringBuilder()
        .append("dtmc\n\n module jpfModel\n")
        .append("state : [0 ..")
        .append(higheststatenum)
        .append("] init 0;\n")
        .append(renderPrismPropertyDeclarations())
        .append(states_by_num.values().stream()
            .map(this::renderPrismState)
            .collect(java.util.stream.Collectors.joining()))
        .append("endmodule")
        .toString();
}

private String renderPrismPropertyDeclarations() {
    return props.stream()
        .map(proposition -> convertPropForSpin(proposition.toString())
            + ": bool init "
            + states_by_num.get(0).getProps().contains(proposition)
            + ";\n")
        .collect(java.util.stream.Collectors.joining());
}

private String renderPrismState(ModelState state) {
    int from = state.getNum();

    return java.util.Optional.ofNullable(model_edges.get(from))
        .map(edges -> "[] state = " + from + " -> "
            + edges.stream()
                .map(to -> renderPrismEdge(from, to))
                .collect(java.util.stream.Collectors.joining(" + "))
            + ";\n")
        .orElse("");
}

private String renderPrismEdge(int from, int to) {
    ModelState target = states_by_num.get(to);

    return printEdge(from, to, OutputFormat.Prism)
        + props.stream()
            .map(proposition -> " & ("
                + convertPropForSpin(proposition.toString())
                + "'= "
                + target.getProps().contains(proposition)
                + ")")
            .collect(java.util.stream.Collectors.joining());
}

private String renderPromelaModel() {
    return new StringBuilder()
        .append(renderPromelaPropertyDeclarations())
        .append("active proctype JPFModel()\n")
        .append("{\n")
        .append(states_by_num.values().stream()
            .map(this::renderPromelaState)
            .collect(java.util.stream.Collectors.joining()))
        .append('}')
        .toString();
}

private String renderPromelaPropertyDeclarations() {
    return props.isEmpty()
        ? ""
        : props.stream()
            .map(proposition -> convertPropForSpin(proposition.toString()))
            .collect(java.util.stream.Collectors.joining(
                ", ",
                "bool ",
                "\n\n"
            ));
}

private String renderPromelaState(ModelState state) {
    int stateNumber = state.getNum();

    return new StringBuilder()
        .append(promelaStateLabel(stateNumber))
        .append(":\n")
        .append(renderPromelaPropertyAssignments(state))
        .append(java.util.Optional.ofNullable(model_edges.get(stateNumber))
            .map(this::renderPromelaTransitions)
            .orElse("\tprintf(\"end state\\n\");\n"))
        .toString();
}

private String renderPromelaPropertyAssignments(ModelState state) {
    return props.stream()
        .map(proposition -> "\t"
            + convertPropForSpin(proposition.toString())
            + " = "
            + state.getProps().contains(proposition)
            + ";\n")
        .collect(java.util.stream.Collectors.joining());
}

private String renderPromelaTransitions(Set<Integer> edges) {
    if (edges.size() > 1) {
        return edges.stream()
            .map(target -> "\t:: goto " + promelaStateLabel(target) + ";\n")
            .collect(java.util.stream.Collectors.joining(
                "",
                "\tif\n",
                "\tfi;\n"
            ));
    }

    return edges.stream()
        .map(target -> "\tgoto " + promelaStateLabel(target) + ";\n")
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
        .append("\n")
        .append("Model Edges:\n")
        .append("=============\n\n")
        .append(model_edges.entrySet().stream()
            .flatMap(entry -> entry.getValue().stream()
                .map(target -> printEdge(
                    entry.getKey(),
                    target,
                    OutputFormat.Default
                )))
            .collect(java.util.stream.Collectors.joining()))
        .toString();
}

private String renderDefaultState(ModelState state) {
    return new StringBuilder()
        .append(state.toVerboseString())
        .append('\n')
        .append(props.stream()
            .map(proposition -> "\t"
                + proposition
                + " = "
                + state.getProps().contains(proposition)
                + ";\n")
            .collect(java.util.stream.Collectors.joining()))
        .toString();
}