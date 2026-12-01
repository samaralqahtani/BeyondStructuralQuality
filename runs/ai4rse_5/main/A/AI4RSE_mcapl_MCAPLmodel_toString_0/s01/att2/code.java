@Override
public String toString() {
	updateOutputFormat();

	switch (output) {
		case Prism:
			return buildPrismModel();
		case Promela:
			return buildPromelaModel();
		case Default:
			return buildDefaultModel();
		default:
			throw new IllegalStateException("Unsupported output format: " + output);
	}
}

private void updateOutputFormat() {
	String target = config.getProperty("ajpf.target_modelchecker");

	if ("spin".equals(target)) {
		output = OutputFormat.Promela;
	}
	if ("prism".equals(target)) {
		output = OutputFormat.Prism;
	}
}

private String buildPrismModel() {
	higheststatenum = states_by_num.size() - 1;

	return new StringBuilder()
			.append("dtmc\n\n module jpfModel\n")
			.append("state : [0 ..")
			.append(higheststatenum)
			.append("] init 0;\n")
			.append(buildPrismPropertyDeclarations())
			.append(states_by_num.values().stream()
					.map(this::buildPrismTransition)
					.collect(java.util.stream.Collectors.joining()))
			.append("endmodule")
			.toString();
}

private String buildPrismPropertyDeclarations() {
	if (props.isEmpty()) {
		return "";
	}

	ModelState initialState = states_by_num.get(0);

	return props.stream()
			.map(proposition -> prismPropertyDeclaration(
					proposition,
					initialState.getProps().contains(proposition)))
			.collect(java.util.stream.Collectors.joining());
}

private String prismPropertyDeclaration(
		Proposition proposition,
		boolean initialValue) {
	return propertyName(proposition)
			+ ": bool init "
			+ initialValue
			+ ";\n";
}

private String buildPrismTransition(ModelState state) {
	int from = state.getNum();
	Set<Integer> destinations = model_edges.get(from);

	if (destinations == null) {
		return "";
	}

	return "[] state = "
			+ from
			+ " -> "
			+ destinations.stream()
					.map(to -> buildPrismEdge(from, to))
					.collect(java.util.stream.Collectors.joining(" + "))
			+ ";\n";
}

private String buildPrismEdge(int from, int to) {
	return printEdge(from, to, OutputFormat.Prism)
			+ buildPrismPropertyUpdates(states_by_num.get(to));
}

private String buildPrismPropertyUpdates(ModelState destination) {
	return props.stream()
			.map(proposition -> " & ("
					+ propertyName(proposition)
					+ "'= "
					+ destination.getProps().contains(proposition)
					+ ")")
			.collect(java.util.stream.Collectors.joining());
}

private String buildPromelaModel() {
	return new StringBuilder()
			.append(buildPromelaPropertyDeclarations())
			.append("active proctype JPFModel()\n")
			.append("{\n")
			.append(states_by_num.values().stream()
					.map(this::buildPromelaState)
					.collect(java.util.stream.Collectors.joining()))
			.append('}')
			.toString();
}

private String buildPromelaPropertyDeclarations() {
	if (props.isEmpty()) {
		return "";
	}

	return "bool "
			+ props.stream()
					.map(this::propertyName)
					.collect(java.util.stream.Collectors.joining(", "))
			+ "\n\n";
}

private String buildPromelaState(ModelState state) {
	return new StringBuilder()
			.append(promelaStateLabel(state.getNum()))
			.append(":\n")
			.append(buildPromelaPropertyAssignments(state))
			.append(buildPromelaTransitions(state.getNum()))
			.toString();
}

private String buildPromelaPropertyAssignments(ModelState state) {
	return props.stream()
			.map(proposition -> "\t"
					+ propertyName(proposition)
					+ " = "
					+ state.getProps().contains(proposition)
					+ ";\n")
			.collect(java.util.stream.Collectors.joining());
}

private String buildPromelaTransitions(int from) {
	Set<Integer> destinations = model_edges.get(from);

	if (destinations == null) {
		return "\tprintf(\"end state\\n\");\n";
	}

	String transitions = destinations.stream()
			.map(this::promelaGoto)
			.collect(java.util.stream.Collectors.joining());

	if (destinations.size() > 1) {
		return "\tif\n" + transitions + "\tfi;\n";
	}

	return transitions;
}

private String promelaGoto(int destination) {
	return "\t"
			+ (model_edgesTransitionPrefix(destination))
			+ "goto "
			+ promelaStateLabel(destination)
			+ ";\n";
}

private String model_edgesTransitionPrefix(int destination) {
	return "";
}

private String promelaStateLabel(int stateNumber) {
	if (stateNumber < 0) {
		return "end_state" + Math.abs(stateNumber);
	}
	return "state" + stateNumber;
}

private String propertyName(Proposition proposition) {
	return convertPropForSpin(proposition.toString());
}

private String buildDefaultModel() {
	return new StringBuilder()
			.append("MODEL PRODUCED BY AJPF\n")
			.append("Model States:\n")
			.append("=============\n\n")
			.append(states_by_num.values().stream()
					.map(this::buildDefaultState)
					.collect(java.util.stream.Collectors.joining()))
			.append("\n")
			.append("Model Edges:\n")
			.append("=============\n\n")
			.append(buildDefaultEdges())
			.toString();
}

private String buildDefaultState(ModelState state) {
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

private String buildDefaultEdges() {
	return model_edges.entrySet().stream()
			.flatMap(entry -> entry.getValue().stream()
					.map(to -> printEdge(
							entry.getKey(),
							to,
							OutputFormat.Default)))
			.collect(java.util.stream.Collectors.joining());
}