@Override
public String toString() {
	updateOutputFormat();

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

private void updateOutputFormat() {
	String target = config.getProperty("ajpf.target_modelchecker");

	if ("spin".equals(target)) {
		output = OutputFormat.Promela;
	} else if ("prism".equals(target)) {
		output = OutputFormat.Prism;
	}
}

private String buildPrismModel() {
	higheststatenum = states_by_num.size() - 1;

	String declarations = props.stream()
			.map(this::toPrismDeclaration)
			.collect(java.util.stream.Collectors.joining());

	String transitions = states_by_num.values().stream()
			.filter(state -> model_edges.get(state.getNum()) != null)
			.map(this::toPrismTransition)
			.collect(java.util.stream.Collectors.joining());

	return new StringBuilder("dtmc\n\n module jpfModel\n")
			.append("state : [0 ..")
			.append(higheststatenum)
			.append("] init 0;\n")
			.append(declarations)
			.append(transitions)
			.append("endmodule")
			.toString();
}

private String toPrismDeclaration(Proposition proposition) {
	ModelState initialState = states_by_num.get(0);

	return convertPropForSpin(proposition.toString())
			+ ": bool init "
			+ initialState.getProps().contains(proposition)
			+ ";\n";
}

private String toPrismTransition(ModelState state) {
	int from = state.getNum();

	String edges = model_edges.get(from).stream()
			.map(to -> toPrismEdge(from, to))
			.collect(java.util.stream.Collectors.joining(" + "));

	return "[] state = " + from + " -> " + edges + ";\n";
}

private String toPrismEdge(int from, int to) {
	ModelState destination = states_by_num.get(to);

	String updates = props.stream()
			.map(proposition -> toPrismPropertyUpdate(proposition, destination))
			.collect(java.util.stream.Collectors.joining());

	return printEdge(from, to, OutputFormat.Prism) + updates;
}

private String toPrismPropertyUpdate(
		Proposition proposition, ModelState destination) {
	return " & ("
			+ convertPropForSpin(proposition.toString())
			+ "'= "
			+ destination.getProps().contains(proposition)
			+ ")";
}

private String buildPromelaModel() {
	String declarations = props.isEmpty()
			? ""
			: "bool " + props.stream()
					.map(proposition ->
							convertPropForSpin(proposition.toString()))
					.collect(java.util.stream.Collectors.joining(", "))
					+ "\n\n";

	String states = states_by_num.values().stream()
			.map(this::toPromelaState)
			.collect(java.util.stream.Collectors.joining());

	return declarations
			+ "active proctype JPFModel()\n"
			+ "{\n"
			+ states
			+ "}";
}

private String toPromelaState(ModelState state) {
	String assignments = props.stream()
			.map(proposition -> toPromelaAssignment(state, proposition))
			.collect(java.util.stream.Collectors.joining());

	Set<Integer> edges = model_edges.get(state.getNum());
	String transitions = edges == null
			? "\tprintf(\"end state\\n\");\n"
			: toPromelaTransitions(edges);

	return toPromelaLabel(state.getNum())
			+ ":\n"
			+ assignments
			+ transitions;
}

private String toPromelaAssignment(
		ModelState state, Proposition proposition) {
	return "\t"
			+ convertPropForSpin(proposition.toString())
			+ " = "
			+ state.getProps().contains(proposition)
			+ ";\n";
}

private String toPromelaTransitions(Set<Integer> edges) {
	String transitions = edges.stream()
			.map(this::toPromelaGoto)
			.collect(java.util.stream.Collectors.joining());

	return edges.size() > 1
			? "\tif\n" + transitions + "\tfi;\n"
			: transitions;
}

private String toPromelaGoto(int destination) {
	return "\t"
			+ (destination < 0 ? ":: " : "")
			+ "goto "
			+ toPromelaLabel(destination)
			+ ";\n";
}

private String toPromelaLabel(int stateNumber) {
	return stateNumber < 0
			? "end_state" + Math.abs(stateNumber)
			: "state" + stateNumber;
}

private String buildDefaultModel() {
	String states = states_by_num.values().stream()
			.map(this::toDefaultState)
			.collect(java.util.stream.Collectors.joining());

	String edges = model_edges.entrySet().stream()
			.flatMap(entry -> entry.getValue().stream()
					.map(to -> printEdge(
							entry.getKey(), to, OutputFormat.Default)))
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

private String toDefaultState(ModelState state) {
	String properties = props.stream()
			.map(proposition -> "\t"
					+ proposition
					+ " = "
					+ state.getProps().contains(proposition)
					+ ";\n")
			.collect(java.util.stream.Collectors.joining());

	return state.toVerboseString() + "\n" + properties;
}