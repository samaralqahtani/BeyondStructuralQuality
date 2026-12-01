@Override
public String toString() {
	updateOutputFormatFromConfig();

	switch (output) {
		case Prism:
			return createPrismModel();
		case Promela:
			return createPromelaModel();
		case Default:
		default:
			return createDefaultModel();
	}
}

private void updateOutputFormatFromConfig() {
	Map<String, OutputFormat> configuredFormats = Map.of(
			"spin", OutputFormat.Promela,
			"prism", OutputFormat.Prism);

	output = java.util.Optional
			.ofNullable(config.getProperty("ajpf.target_modelchecker"))
			.map(configuredFormats::get)
			.orElse(output);
}

private String createPrismModel() {
	higheststatenum = states_by_num.size() - 1;

	return "dtmc\n\n module jpfModel\n"
			+ "state : [0 .." + higheststatenum + "] init 0;\n"
			+ createPrismPropertyDeclarations()
			+ states_by_num.values().stream()
					.map(this::createPrismTransitions)
					.collect(java.util.stream.Collectors.joining())
			+ "endmodule";
}

private String createPrismPropertyDeclarations() {
	return props.stream()
			.map(this::createPrismPropertyDeclaration)
			.collect(java.util.stream.Collectors.joining());
}

private String createPrismPropertyDeclaration(Proposition proposition) {
	return convertPropForSpin(proposition.toString())
			+ ": bool init "
			+ states_by_num.get(0).getProps().contains(proposition)
			+ ";\n";
}

private String createPrismTransitions(ModelState state) {
	int source = state.getNum();

	return java.util.Optional.ofNullable(model_edges.get(source))
			.map(targets -> createPrismTransition(source, targets))
			.orElse("");
}

private String createPrismTransition(int source, Set<Integer> targets) {
	return "[] state = " + source + " -> "
			+ targets.stream()
					.map(target -> createPrismEdge(source, target))
					.collect(java.util.stream.Collectors.joining(" + "))
			+ ";\n";
}

private String createPrismEdge(int source, int target) {
	return printEdge(source, target, OutputFormat.Prism)
			+ props.stream()
					.map(proposition -> createPrismPropertyUpdate(
							states_by_num.get(target), proposition))
					.collect(java.util.stream.Collectors.joining());
}

private String createPrismPropertyUpdate(
		ModelState targetState,
		Proposition proposition) {
	return " & ("
			+ convertPropForSpin(proposition.toString())
			+ "'= "
			+ targetState.getProps().contains(proposition)
			+ ")";
}

private String createPromelaModel() {
	return createPromelaPropertyDeclarations()
			+ "active proctype JPFModel()\n"
			+ "{\n"
			+ states_by_num.values().stream()
					.map(this::createPromelaState)
					.collect(java.util.stream.Collectors.joining())
			+ "}";
}

private String createPromelaPropertyDeclarations() {
	String names = props.stream()
			.map(proposition -> convertPropForSpin(proposition.toString()))
			.collect(java.util.stream.Collectors.joining(", "));

	return java.util.Optional.of(names)
			.filter(value -> !value.isEmpty())
			.map(value -> "bool " + value + "\n\n")
			.orElse("");
}

private String createPromelaState(ModelState state) {
	return createPromelaStateName(state.getNum())
			+ ":\n"
			+ createPromelaPropertyAssignments(state)
			+ createPromelaTransitions(state.getNum());
}

private String createPromelaPropertyAssignments(ModelState state) {
	return props.stream()
			.map(proposition -> "\t"
					+ convertPropForSpin(proposition.toString())
					+ " = "
					+ state.getProps().contains(proposition)
					+ ";\n")
			.collect(java.util.stream.Collectors.joining());
}

private String createPromelaTransitions(int source) {
	return java.util.Optional.ofNullable(model_edges.get(source))
			.map(this::formatPromelaTransitions)
			.orElse("\tprintf(\"end state\\n\");\n");
}

private String formatPromelaTransitions(Set<Integer> targets) {
	String directTransition = targets.stream()
			.map(target -> createPromelaGoto(target, "\t"))
			.collect(java.util.stream.Collectors.joining());

	String choiceTransition = "\tif\n"
			+ targets.stream()
					.map(target -> createPromelaGoto(target, "\t:: "))
					.collect(java.util.stream.Collectors.joining())
			+ "\tfi;\n";

	return java.util.Arrays.asList("", directTransition, choiceTransition)
			.get(Math.min(targets.size(), 2));
}

private String createPromelaGoto(int target, String prefix) {
	return prefix + "goto " + createPromelaStateName(target) + ";\n";
}

private String createPromelaStateName(int stateNumber) {
	String[] prefixes = {"state", "end_state"};
	int prefixIndex = Math.max(0, -Integer.signum(stateNumber));
	return prefixes[prefixIndex] + Math.abs(stateNumber);
}

private String createDefaultModel() {
	return "MODEL PRODUCED BY AJPF\n"
			+ "Model States:\n"
			+ "=============\n\n"
			+ states_by_num.values().stream()
					.map(this::createDefaultState)
					.collect(java.util.stream.Collectors.joining())
			+ "\n"
			+ "Model Edges:\n"
			+ "=============\n\n"
			+ createDefaultEdges();
}

private String createDefaultState(ModelState state) {
	return state.toVerboseString()
			+ "\n"
			+ props.stream()
					.map(proposition -> "\t"
							+ proposition
							+ " = "
							+ state.getProps().contains(proposition)
							+ ";\n")
					.collect(java.util.stream.Collectors.joining());
}

private String createDefaultEdges() {
	return model_edges.entrySet().stream()
			.flatMap(entry -> entry.getValue().stream()
					.map(target -> printEdge(
							entry.getKey(),
							target,
							OutputFormat.Default)))
			.collect(java.util.stream.Collectors.joining());
}