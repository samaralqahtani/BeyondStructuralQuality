@Override
public String toString() {
	updateOutputFormatFromConfig();

	switch (output) {
		case Prism:
			return toPrism();
		case Promela:
			return toPromela();
		default:
			return toDefaultFormat();
	}
}

private void updateOutputFormatFromConfig() {
	String target = config.getProperty("ajpf.target_modelchecker");
	if ("spin".equals(target)) {
		output = OutputFormat.Promela;
	}
	if ("prism".equals(target)) {
		output = OutputFormat.Prism;
	}
}

private String toPrism() {
	higheststatenum = states_by_num.size() - 1;

	return new StringBuilder("dtmc\n\n module jpfModel\n")
			.append("state : [0 ..")
			.append(higheststatenum)
			.append("] init 0;\n")
			.append(prismInitialProperties())
			.append(states_by_num.values().stream()
					.map(this::prismTransitions)
					.collect(java.util.stream.Collectors.joining()))
			.append("endmodule")
			.toString();
}

private String prismInitialProperties() {
	ModelState initialState = states_by_num.get(0);
	if (props.isEmpty()) {
		return "";
	}

	return props.stream()
			.map(property -> propertyName(property)
					+ ": bool init "
					+ initialState.getProps().contains(property)
					+ ";\n")
			.collect(java.util.stream.Collectors.joining());
}

private String prismTransitions(ModelState state) {
	int from = state.getNum();
	Set<Integer> destinations = model_edges.get(from);
	if (destinations == null) {
		return "";
	}

	String transitions = destinations.stream()
			.map(destination -> prismTransition(from, destination))
			.collect(java.util.stream.Collectors.joining(" + "));

	return "[] state = " + from + " -> " + transitions + ";\n";
}

private String prismTransition(int from, int destination) {
	ModelState destinationState = states_by_num.get(destination);

	return printEdge(from, destination, OutputFormat.Prism)
			+ props.stream()
					.map(property -> prismPropertyUpdate(property, destinationState))
					.collect(java.util.stream.Collectors.joining());
}

private String prismPropertyUpdate(
		Proposition property, ModelState destinationState) {
	return " & ("
			+ propertyName(property)
			+ "'= "
			+ destinationState.getProps().contains(property)
			+ ")";
}

private String toPromela() {
	return new StringBuilder()
			.append(promelaDeclarations())
			.append("active proctype JPFModel()\n")
			.append("{\n")
			.append(states_by_num.values().stream()
					.map(this::promelaState)
					.collect(java.util.stream.Collectors.joining()))
			.append('}')
			.toString();
}

private String promelaDeclarations() {
	if (props.isEmpty()) {
		return "";
	}

	return "bool "
			+ props.stream()
					.map(this::propertyName)
					.collect(java.util.stream.Collectors.joining(", "))
			+ "\n\n";
}

private String promelaState(ModelState state) {
	return new StringBuilder()
			.append(promelaStateLabel(state.getNum()))
			.append(":\n")
			.append(promelaPropertyAssignments(state))
			.append(promelaTransitions(state.getNum()))
			.toString();
}

private String promelaPropertyAssignments(ModelState state) {
	return props.stream()
			.map(property -> "\t"
					+ propertyName(property)
					+ " = "
					+ state.getProps().contains(property)
					+ ";\n")
			.collect(java.util.stream.Collectors.joining());
}

private String promelaTransitions(int stateNumber) {
	Set<Integer> destinations = model_edges.get(stateNumber);
	if (destinations == null) {
		return "\tprintf(\"end state\\n\");\n";
	}
	if (destinations.size() > 1) {
		return promelaChoice(destinations);
	}
	return promelaDirectTransition(destinations);
}

private String promelaChoice(Set<Integer> destinations) {
	return "\tif\n"
			+ destinations.stream()
					.map(destination -> "\t:: goto "
							+ promelaStateLabel(destination)
							+ ";\n")
					.collect(java.util.stream.Collectors.joining())
			+ "\tfi;\n";
}

private String promelaDirectTransition(Set<Integer> destinations) {
	return destinations.stream()
			.map(destination -> "\tgoto "
					+ promelaStateLabel(destination)
					+ ";\n")
			.collect(java.util.stream.Collectors.joining());
}

private String promelaStateLabel(int stateNumber) {
	return stateNumber < 0
			? "end_state" + Math.abs(stateNumber)
			: "state" + stateNumber;
}

private String toDefaultFormat() {
	return new StringBuilder()
			.append("MODEL PRODUCED BY AJPF\n")
			.append("Model States:\n")
			.append("=============\n\n")
			.append(states_by_num.values().stream()
					.map(this::defaultState)
					.collect(java.util.stream.Collectors.joining()))
			.append("\n")
			.append("Model Edges:\n")
			.append("=============\n\n")
			.append(model_edges.entrySet().stream()
					.map(this::defaultEdges)
					.collect(java.util.stream.Collectors.joining()))
			.toString();
}

private String defaultState(ModelState state) {
	return state.toVerboseString()
			+ "\n"
			+ props.stream()
					.map(property -> "\t"
							+ property
							+ " = "
							+ state.getProps().contains(property)
							+ ";\n")
					.collect(java.util.stream.Collectors.joining());
}

private String defaultEdges(Map.Entry<Integer, Set<Integer>> entry) {
	int from = entry.getKey();

	return entry.getValue().stream()
			.map(to -> printEdge(from, to, OutputFormat.Default))
			.collect(java.util.stream.Collectors.joining());
}

private String propertyName(Proposition property) {
	return convertPropForSpin(property.toString());
}