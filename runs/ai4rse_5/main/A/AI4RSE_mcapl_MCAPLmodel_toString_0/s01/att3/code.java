@Override
public String toString() {
	updateOutputFormat();

	switch (output) {
		case Prism:
			return createPrismModel();
		case Promela:
			return createPromelaModel();
		case Default:
			return createDefaultModel();
		default:
			throw new IllegalStateException("Unsupported output format: " + output);
	}
}

private void updateOutputFormat() {
	String targetModelChecker =
			config.getProperty("ajpf.target_modelchecker");

	if ("spin".equals(targetModelChecker)) {
		output = OutputFormat.Promela;
	} else if ("prism".equals(targetModelChecker)) {
		output = OutputFormat.Prism;
	}
}

private String createPrismModel() {
	higheststatenum = states_by_num.size() - 1;

	StringBuilder model = new StringBuilder();
	model.append("dtmc\n\n module jpfModel\n")
			.append("state : [0 ..")
			.append(higheststatenum)
			.append("] init 0;\n");

	appendPrismPropertyDeclarations(model);
	appendPrismTransitions(model);

	return model.append("endmodule").toString();
}

private void appendPrismPropertyDeclarations(StringBuilder model) {
	for (Proposition proposition : props) {
		model.append(propertyName(proposition))
				.append(": bool init ")
				.append(states_by_num.get(0).getProps().contains(proposition))
				.append(";\n");
	}
}

private void appendPrismTransitions(StringBuilder model) {
	for (ModelState state : states_by_num.values()) {
		appendPrismTransition(model, state);
	}
}

private void appendPrismTransition(
		StringBuilder model,
		ModelState state) {
	int source = state.getNum();
	Set<Integer> destinations = model_edges.get(source);

	if (destinations == null) {
		return;
	}

	model.append("[] state = ")
			.append(source)
			.append(" -> ");

	String separator = "";
	for (int destination : destinations) {
		model.append(separator);
		appendPrismEdge(model, source, destination);
		separator = " + ";
	}

	model.append(";\n");
}

private void appendPrismEdge(
		StringBuilder model,
		int source,
		int destination) {
	model.append(printEdge(source, destination, OutputFormat.Prism));

	ModelState destinationState = states_by_num.get(destination);
	for (Proposition proposition : props) {
		model.append(" & (")
				.append(propertyName(proposition))
				.append("'= ")
				.append(destinationState.getProps().contains(proposition))
				.append(')');
	}
}

private String createPromelaModel() {
	StringBuilder model = new StringBuilder();

	appendPromelaPropertyDeclarations(model);
	model.append("active proctype JPFModel()\n")
			.append("{\n");

	for (ModelState state : states_by_num.values()) {
		appendPromelaState(model, state);
	}

	return model.append('}').toString();
}

private void appendPromelaPropertyDeclarations(StringBuilder model) {
	if (props.isEmpty()) {
		return;
	}

	model.append("bool ");

	String separator = "";
	for (Proposition proposition : props) {
		model.append(separator).append(propertyName(proposition));
		separator = ", ";
	}

	model.append("\n\n");
}

private void appendPromelaState(
		StringBuilder model,
		ModelState state) {
	model.append(promelaStateLabel(state.getNum()))
			.append(":\n");

	appendPromelaPropertyAssignments(model, state);
	appendPromelaTransitions(model, model_edges.get(state.getNum()));
}

private void appendPromelaPropertyAssignments(
		StringBuilder model,
		ModelState state) {
	for (Proposition proposition : props) {
		model.append('\t')
				.append(propertyName(proposition))
				.append(" = ")
				.append(state.getProps().contains(proposition))
				.append(";\n");
	}
}

private void appendPromelaTransitions(
		StringBuilder model,
		Set<Integer> destinations) {
	if (destinations == null) {
		model.append("\tprintf(\"end state\\n\");\n");
		return;
	}

	if (destinations.size() > 1) {
		appendPromelaChoice(model, destinations);
		return;
	}

	appendPromelaGotos(model, destinations, "\t");
}

private void appendPromelaChoice(
		StringBuilder model,
		Set<Integer> destinations) {
	model.append("\tif\n");
	appendPromelaGotos(model, destinations, "\t:: ");
	model.append("\tfi;\n");
}

private void appendPromelaGotos(
		StringBuilder model,
		Set<Integer> destinations,
		String prefix) {
	for (int destination : destinations) {
		model.append(prefix)
				.append("goto ")
				.append(promelaStateLabel(destination))
				.append(";\n");
	}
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

private String createDefaultModel() {
	StringBuilder model = new StringBuilder();

	model.append("MODEL PRODUCED BY AJPF\n")
			.append("Model States:\n")
			.append("=============\n\n");

	appendDefaultStates(model);

	model.append("\n")
			.append("Model Edges:\n")
			.append("=============\n\n");

	appendDefaultEdges(model);
	return model.toString();
}

private void appendDefaultStates(StringBuilder model) {
	for (ModelState state : states_by_num.values()) {
		model.append(state.toVerboseString()).append('\n');
		appendDefaultProperties(model, state);
	}
}

private void appendDefaultProperties(
		StringBuilder model,
		ModelState state) {
	for (Proposition proposition : props) {
		model.append('\t')
				.append(proposition)
				.append(" = ")
				.append(state.getProps().contains(proposition))
				.append(";\n");
	}
}

private void appendDefaultEdges(StringBuilder model) {
	for (java.util.Map.Entry<Integer, Set<Integer>> entry
			: model_edges.entrySet()) {
		appendDefaultEdges(model, entry.getKey(), entry.getValue());
	}
}

private void appendDefaultEdges(
		StringBuilder model,
		int source,
		Set<Integer> destinations) {
	for (int destination : destinations) {
		model.append(printEdge(
				source,
				destination,
				OutputFormat.Default));
	}
}