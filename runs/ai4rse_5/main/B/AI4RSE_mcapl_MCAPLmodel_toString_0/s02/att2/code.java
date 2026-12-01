@Override
public String toString() {
    Map<String, OutputFormat> configuredFormats = new HashMap<>();
    configuredFormats.put("spin", OutputFormat.Promela);
    configuredFormats.put("prism", OutputFormat.Prism);
    output = configuredFormats.getOrDefault(
            config.getProperty("ajpf.target_modelchecker"), output);

    Map<OutputFormat, java.util.function.Supplier<String>> renderers =
            new HashMap<>();
    renderers.put(OutputFormat.Prism, this::buildPrismModel);
    renderers.put(OutputFormat.Promela, this::buildPromelaModel);
    renderers.put(OutputFormat.Default, this::buildDefaultModel);

    return renderers.get(output).get();
}

private String buildPrismModel() {
    higheststatenum = states_by_num.size() - 1;
    ModelState initialState = states_by_num.get(0);

    String initialProperties = props.stream()
            .map(proposition ->
                    convertPropForSpin(proposition.toString())
                            + ": bool init "
                            + initialState.getProps().contains(proposition)
                            + ";\n")
            .collect(java.util.stream.Collectors.joining());

    String transitions = states_by_num.values().stream()
            .filter(state -> model_edges.get(state.getNum()) != null)
            .map(this::buildPrismTransition)
            .collect(java.util.stream.Collectors.joining());

    return new StringBuilder("dtmc\n\n module jpfModel\n")
            .append("state : [0 ..")
            .append(higheststatenum)
            .append("] init 0;\n")
            .append(initialProperties)
            .append(transitions)
            .append("endmodule")
            .toString();
}

private String buildPrismTransition(ModelState state) {
    int from = state.getNum();

    String edges = model_edges.get(from).stream()
            .map(destination -> {
                ModelState destinationState = states_by_num.get(destination);

                String propertyUpdates = props.stream()
                        .map(proposition ->
                                " & ("
                                        + convertPropForSpin(proposition.toString())
                                        + "'= "
                                        + destinationState.getProps()
                                                .contains(proposition)
                                        + ")")
                        .collect(java.util.stream.Collectors.joining());

                return printEdge(from, destination, output)
                        + propertyUpdates;
            })
            .collect(java.util.stream.Collectors.joining(" + "));

    return "[] state = " + from + " -> " + edges + ";\n";
}

private String buildPromelaModel() {
    String propertyNames = props.stream()
            .map(proposition -> convertPropForSpin(proposition.toString()))
            .collect(java.util.stream.Collectors.joining(", "));

    String declarations = props.stream()
            .findAny()
            .map(ignored -> "bool " + propertyNames + "\n\n")
            .orElse("");

    String states = states_by_num.values().stream()
            .map(this::buildPromelaState)
            .collect(java.util.stream.Collectors.joining());

    return declarations
            + "active proctype JPFModel()\n"
            + "{\n"
            + states
            + "}";
}

private String buildPromelaState(ModelState state) {
    int stateNumber = state.getNum();

    String assignments = props.stream()
            .map(proposition ->
                    "\t"
                            + convertPropForSpin(proposition.toString())
                            + " = "
                            + state.getProps().contains(proposition)
                            + ";\n")
            .collect(java.util.stream.Collectors.joining());

    String transitions = java.util.Optional
            .ofNullable(model_edges.get(stateNumber))
            .map(this::buildPromelaTransitions)
            .orElse("\tprintf(\"end state\\n\");\n");

    return promelaStateName(stateNumber)
            + ":\n"
            + assignments
            + transitions;
}

private String buildPromelaTransitions(Set<Integer> destinations) {
    int transitionStyle = Math.min(destinations.size(), 2);

    String[] openings = {"", "", "\tif\n"};
    String[] linePrefixes = {"", "\tgoto ", "\t:: goto "};
    String[] closings = {"", "", "\tfi;\n"};

    String transitions = destinations.stream()
            .map(destination ->
                    linePrefixes[transitionStyle]
                            + promelaStateName(destination)
                            + ";\n")
            .collect(java.util.stream.Collectors.joining());

    return openings[transitionStyle]
            + transitions
            + closings[transitionStyle];
}

private String promelaStateName(int stateNumber) {
    String[] prefixes = {"state", "end_state"};
    return prefixes[stateNumber >>> 31] + Math.abs(stateNumber);
}

private String buildDefaultModel() {
    String states = states_by_num.values().stream()
            .map(state -> {
                String properties = props.stream()
                        .map(proposition ->
                                "\t"
                                        + proposition
                                        + " = "
                                        + state.getProps().contains(proposition)
                                        + ";\n")
                        .collect(java.util.stream.Collectors.joining());

                return state.toVerboseString() + "\n" + properties;
            })
            .collect(java.util.stream.Collectors.joining());

    String edges = model_edges.entrySet().stream()
            .flatMap(entry -> entry.getValue().stream()
                    .map(destination ->
                            printEdge(entry.getKey(), destination, output)))
            .collect(java.util.stream.Collectors.joining());

    return "MODEL PRODUCED BY AJPF\n"
            + "Model States:\n"
            + "=============\n\n"
            + states
            + "\n"
            + "Model Edges:\n"
            + "=============\n\n"
            + edges;
}