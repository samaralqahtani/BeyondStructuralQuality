@Override
public String toString() {
	updateOutputFormatFromConfig();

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

private void updateOutputFormatFromConfig() {
	if (!config.containsKey("ajpf.target_modelchecker")) {
		return;
	}

	String targetModelChecker = config.getProperty("ajpf.target_modelchecker");
	if ("spin".equals(targetModelChecker)) {
		output = OutputFormat.Promela;
	} else if ("prism".equals(targetModelChecker)) {
		output = OutputFormat.Prism;
	}
}

private String buildPrismModel() {
	StringBuilder model = new StringBuilder("dtmc\n\n module jpfModel\n");

	higheststatenum = states_by_num.size() - 1;
	model.append("state : [0 ..")
			.append(higheststatenum)
			.append("] init 0;\n");

	appendPrismInitialProperties(model);

	for (ModelState state : states_by_num.values()) {
		appendPrismTransitions(model, state);
	}

	return model.append("endmodule").toString();
}

private void appendPrismInitialProperties(StringBuilder model) {
	if (props.isEmpty()) {
		return;
	}

	ModelState initialState = states_by_num.get(0);
	for (Proposition proposition : props) {
		model.append(convertPropForSpin(proposition.toString()))
				.append(": bool init ")
				.append(initialState.getProps().contains(proposition))
				.append(";\n");
	}
}

private void appendPrismTransitions(StringBuilder model, ModelState state) {
	int from = state.getNum();
	Set<Integer> edges = model_edges.get(from);
	if (edges == null) {
		return;
	}

	model.append("[] state = ")
			.append(from)
			.append(" -> ");

	boolean firstEdge = true;
	for (int to : edges) {
		if (!firstEdge) {
			model.append(" + ");
		}
		firstEdge = false;

		model.append(printEdge(from, to, OutputFormat.Prism));
		appendPrismPropertyUpdates(model, states_by_num.get(to));
	}

	model.append(";\n");
}

private void appendPrismPropertyUpdates(
		StringBuilder model, ModelState destinationState) {
	for (Proposition proposition : props) {
		model.append(" & (")
				.append(convertPropForSpin(proposition.toString()))
				.append("'= ")
				.append(destinationState.getProps().contains(proposition))
				.append(')');
	}
}

private String buildPromelaModel() {
	StringBuilder model = new StringBuilder();
	Map<Proposition, String> propertyNames = appendPromelaDeclarations(model);

	model.append("active proctype JPFModel()\n")
			.append("{\n");

	for (ModelState state : states_by_num.values()) {
		appendPromelaState(model, state, propertyNames);
	}

	return model.append('}').toString();
}

private Map<Proposition, String> appendPromelaDeclarations(
		StringBuilder model) {
	Map<Proposition, String> propertyNames = new HashMap<>();

	if (props.isEmpty()) {
		return propertyNames;
	}

	model.append("bool ");
	boolean firstProperty = true;
	for (Proposition proposition : props) {
		if (!firstProperty) {
			model.append(", ");
		}
		firstProperty = false;

		String propertyName = convertPropForSpin(proposition.toString());
		model.append(propertyName);
		propertyNames.put(proposition, propertyName);
	}
	model.append("\n\n");

	return propertyNames;
}

private void appendPromelaState(
		StringBuilder model,
		ModelState state,
		Map<Proposition, String> propertyNames) {
	int stateNumber = state.getNum();

	model.append(promelaStateLabel(stateNumber))
			.append(":\n");

	appendPromelaPropertyAssignments(model, state, propertyNames);

	Set<Integer> edges = model_edges.get(stateNumber);
	if (edges == null) {
		model.append("\tprintf(\"end state\\n\");\n");
	} else if (edges.size() > 1) {
		appendPromelaChoice(model, edges);
	} else {
		appendPromelaDirectTransition(model, edges);
	}
}

private void appendPromelaPropertyAssignments(
		StringBuilder model,
		ModelState state,
		Map<Proposition, String> propertyNames) {
	for (Proposition proposition : props) {
		model.append('\t')
				.append(propertyNames.get(proposition))
				.append(" = ")
				.append(state.getProps().contains(proposition))
				.append(";\n");
	}
}

private void appendPromelaChoice(
		StringBuilder model, Set<Integer> destinations) {
	model.append("\tif\n");
	for (int destination : destinations) {
		model.append("\t:: goto ")
				.append(promelaStateLabel(destination))
				.append(";\n");
	}
	model.append("\tfi;\n");
}

private void appendPromelaDirectTransition(
		StringBuilder model, Set<Integer> destinations) {
	for (int destination : destinations) {
		model.append("\tgoto ")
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

private String buildDefaultModel() {
	StringBuilder model = new StringBuilder()
			.append("MODEL PRODUCED BY AJPF\n")
			.append("Model States:\n")
			.append("=============\n\n");

	for (ModelState state : states_by_num.values()) {
		appendDefaultState(model, state);
	}

	model.append("\n")
			.append("Model Edges:\n")
			.append("=============\n\n");

	for (Map.Entry<Integer, Set<Integer>> entry : model_edges.entrySet()) {
		int from = entry.getKey();
		for (int to : entry.getValue()) {
			model.append(printEdge(from, to, OutputFormat.Default));
		}
	}

	return model.toString();
}

private void appendDefaultState(StringBuilder model, ModelState state) {
	model.append(state.toVerboseString())
			.append('\n');

	for (Proposition proposition : props) {
		model.append('\t')
				.append(proposition)
				.append(" = ")
				.append(state.getProps().contains(proposition))
				.append(";\n");
	}
}