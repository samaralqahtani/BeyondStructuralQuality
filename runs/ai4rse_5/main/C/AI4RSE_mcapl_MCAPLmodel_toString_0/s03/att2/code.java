@Override
public String toString() {
	updateOutputFormatFromConfig();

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

private void updateOutputFormatFromConfig() {
	if (!config.containsKey("ajpf.target_modelchecker")) {
		return;
	}

	String target = config.getProperty("ajpf.target_modelchecker");
	switch (target) {
		case "spin":
			output = OutputFormat.Promela;
			break;
		case "prism":
			output = OutputFormat.Prism;
			break;
		default:
			break;
	}
}

private String renderPrismModel() {
	higheststatenum = states_by_num.size() - 1;

	return new StringBuilder("dtmc\n\n module jpfModel\n")
			.append("state : [0 ..")
			.append(higheststatenum)
			.append("] init 0;\n")
			.append(renderPrismInitialProperties())
			.append(states_by_num.values().stream()
					.map(this::renderPrismState)
					.collect(java.util.stream.Collectors.joining()))
			.append("endmodule")
			.toString();
}

private String renderPrismInitialProperties() {
	ModelState initialState = states_by_num.get(0);

	return props.stream()
			.map(proposition -> renderPrismInitialProperty(
					proposition, initialState))
			.collect(java.util.stream.Collectors.joining());
}

private String renderPrismInitialProperty(
		Proposition proposition, ModelState initialState) {
	return new StringBuilder()
			.append(propertyName(proposition))
			.append(": bool init ")
			.append(initialState.getProps().contains(proposition))
			.append(";\n")
			.toString();
}

private String renderPrismState(ModelState state) {
	int from = state.getNum();
	Set<Integer> destinations = model_edges.get(from);

	if (destinations == null) {
		return "";
	}

	return new StringBuilder()
			.append("[] state = ")
			.append(from)
			.append(" -> ")
			.append(destinations.stream()
					.map(to -> renderPrismEdge(from, to))
					.collect(java.util.stream.Collectors.joining(" + ")))
			.append(";\n")
			.toString();
}

private String renderPrismEdge(int from, int to) {
	return new StringBuilder(printEdge(from, to, OutputFormat.Prism))
			.append(renderPrismPropertyUpdates(states_by_num.get(to)))
			.toString();
}

private String renderPrismPropertyUpdates(ModelState destination) {
	return props.stream()
			.map(proposition -> renderPrismPropertyUpdate(
					proposition, destination))
			.collect(java.util.stream.Collectors.joining());
}

private String renderPrismPropertyUpdate(
		Proposition proposition, ModelState destination) {
	return new StringBuilder(" & (")
			.append(propertyName(proposition))
			.append("'= ")
			.append(destination.getProps().contains(proposition))
			.append(')')
			.toString();
}

private String renderPromelaModel() {
	return new StringBuilder()
			.append(renderPromelaPropertyDeclaration())
			.append("active proctype JPFModel()\n")
			.append("{\n")
			.append(states_by_num.values().stream()
					.map(this::renderPromelaState)
					.collect(java.util.stream.Collectors.joining()))
			.append('}')
			.toString();
}

private String renderPromelaPropertyDeclaration() {
	if (props.isEmpty()) {
		return "";
	}

	return props.stream()
			.map(this::propertyName)
			.collect(java.util.stream.Collectors.joining(
					", ", "bool ", "\n\n"));
}

private String renderPromelaState(ModelState state) {
	return new StringBuilder()
			.append(promelaStateName(state.getNum()))
			.append(":\n")
			.append(renderPromelaPropertyAssignments(state))
			.append(renderPromelaTransitions(
					model_edges.get(state.getNum())))
			.toString();
}

private String renderPromelaPropertyAssignments(ModelState state) {
	return props.stream()
			.map(proposition -> new StringBuilder("\t")
					.append(propertyName(proposition))
					.append(" = ")
					.append(state.getProps().contains(proposition))
					.append(";\n")
					.toString())
			.collect(java.util.stream.Collectors.joining());
}

private String renderPromelaTransitions(Set<Integer> destinations) {
	if (destinations == null) {
		return "\tprintf(\"end state\\n\");\n";
	}

	if (destinations.size() > 1) {
		return destinations.stream()
				.map(destination -> renderPromelaGoto(
						destination, "\t:: "))
				.collect(java.util.stream.Collectors.joining(
						"", "\tif\n", "\tfi;\n"));
	}

	return destinations.stream()
			.map(destination -> renderPromelaGoto(destination, "\t"))
			.collect(java.util.stream.Collectors.joining());
}

private String renderPromelaGoto(int destination, String prefix) {
	return new StringBuilder(prefix)
			.append("goto ")
			.append(promelaStateName(destination))
			.append(";\n")
			.toString();
}

private String promelaStateName(int stateNumber) {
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
			.append(renderDefaultEdges())
			.toString();
}

private String renderDefaultState(ModelState state) {
	return new StringBuilder()
			.append(state.toVerboseString())
			.append('\n')
			.append(props.stream()
					.map(proposition -> renderDefaultProperty(
							proposition, state))
					.collect(java.util.stream.Collectors.joining()))
			.toString();
}

private String renderDefaultProperty(
		Proposition proposition, ModelState state) {
	return new StringBuilder("\t")
			.append(proposition)
			.append(" = ")
			.append(state.getProps().contains(proposition))
			.append(";\n")
			.toString();
}

private String renderDefaultEdges() {
	return model_edges.entrySet().stream()
			.flatMap(entry -> entry.getValue().stream()
					.map(to -> printEdge(
							entry.getKey(), to, OutputFormat.Default)))
			.collect(java.util.stream.Collectors.joining());
}

private String propertyName(Proposition proposition) {
	return convertPropForSpin(proposition.toString());
}