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
	String targetModelChecker = config.getProperty("ajpf.target_modelchecker");

	if ("spin".equals(targetModelChecker)) {
		output = OutputFormat.Promela;
	} else if ("prism".equals(targetModelChecker)) {
		output = OutputFormat.Prism;
	}
}

private String buildPrismModel() {
	StringBuilder model = new StringBuilder();
	int maximumStateNumber = states_by_num.size() - 1;

	higheststatenum = maximumStateNumber;

	model.append("dtmc\n\n module jpfModel\n")
		 .append("state : [0 ..")
		 .append(maximumStateNumber)
		 .append("] init 0;\n");

	appendPrismPropertyDeclarations(model);

	for (ModelState state : states_by_num.values()) {
		appendPrismTransitions(model, state);
	}

	return model.append("endmodule").toString();
}

private void appendPrismPropertyDeclarations(StringBuilder model) {
	if (props.isEmpty()) {
		return;
	}

	ModelState initialState = states_by_num.get(0);
	for (Proposition proposition : props) {
		String propertyName = convertPropForSpin(proposition.toString());

		model.append(propertyName)
			 .append(": bool init ")
			 .append(initialState.getProps().contains(proposition))
			 .append(";\n");
	}
}

private void appendPrismTransitions(StringBuilder model, ModelState state) {
	int from = state.getNum();
	Set<Integer> destinations = model_edges.get(from);

	if (destinations == null) {
		return;
	}

	model.append("[] state = ")
		 .append(from)
		 .append(" -> ");

	boolean firstDestination = true;
	for (int to : destinations) {
		if (!firstDestination) {
			model.append(" + ");
		}
		firstDestination = false;

		model.append(printEdge(from, to, output));
		appendPrismPropertyUpdates(model, states_by_num.get(to));
	}

	model.append(";\n");
}

private void appendPrismPropertyUpdates(
		StringBuilder model, ModelState destinationState) {
	for (Proposition proposition : props) {
		String propertyName = convertPropForSpin(proposition.toString());

		model.append(" & (")
			 .append(propertyName)
			 .append("'= ")
			 .append(destinationState.getProps().contains(proposition))
			 .append(')');
	}
}

private String buildPromelaModel() {
	StringBuilder model = new StringBuilder();
	HashMap<Proposition, String> propertyNames = createPropertyNames();

	appendPromelaPropertyDeclarations(model, propertyNames);

	model.append("active proctype JPFModel()\n")
		 .append("{\n");

	for (ModelState state : states_by_num.values()) {
		appendPromelaState(model, state, propertyNames);
	}

	return model.append('}').toString();
}

private HashMap<Proposition, String> createPropertyNames() {
	HashMap<Proposition, String> propertyNames =
			new HashMap<Proposition, String>();

	for (Proposition proposition : props) {
		propertyNames.put(
				proposition,
				convertPropForSpin(proposition.toString()));
	}

	return propertyNames;
}

private void appendPromelaPropertyDeclarations(
		StringBuilder model,
		HashMap<Proposition, String> propertyNames) {
	if (props.isEmpty()) {
		return;
	}

	model.append("bool ");

	boolean firstProperty = true;
	for (Proposition proposition : props) {
		if (!firstProperty) {
			model.append(", ");
		}
		firstProperty = false;
		model.append(propertyNames.get(proposition));
	}

	model.append("\n\n");
}

private void appendPromelaState(
		StringBuilder model,
		ModelState state,
		HashMap<Proposition, String> propertyNames) {
	int stateNumber = state.getNum();

	model.append(toPromelaStateLabel(stateNumber))
		 .append(":\n");

	appendPromelaPropertyAssignments(model, state, propertyNames);
	appendPromelaTransitions(model, stateNumber);
}

private void appendPromelaPropertyAssignments(
		StringBuilder model,
		ModelState state,
		HashMap<Proposition, String> propertyNames) {
	for (Proposition proposition : props) {
		model.append('\t')
			 .append(propertyNames.get(proposition))
			 .append(" = ")
			 .append(state.getProps().contains(proposition))
			 .append(";\n");
	}
}

private void appendPromelaTransitions(StringBuilder model, int from) {
	Set<Integer> destinations = model_edges.get(from);

	if (destinations == null) {
		model.append("\tprintf(\"end state\\n\");\n");
		return;
	}

	if (destinations.size() > 1) {
		model.append("\tif\n");
		for (int to : destinations) {
			model.append("\t:: goto ")
				 .append(toPromelaStateLabel(to))
				 .append(";\n");
		}
		model.append("\tfi;\n");
		return;
	}

	for (int to : destinations) {
		model.append("\tgoto ")
			 .append(toPromelaStateLabel(to))
			 .append(";\n");
	}
}

private String toPromelaStateLabel(int stateNumber) {
	return stateNumber < 0
			? "end_state" + Math.abs(stateNumber)
			: "state" + stateNumber;
}

private String buildDefaultModel() {
	StringBuilder model = new StringBuilder();

	model.append("MODEL PRODUCED BY AJPF\n")
		 .append("Model States:\n")
		 .append("=============\n\n");

	for (ModelState state : states_by_num.values()) {
		appendDefaultState(model, state);
	}

	model.append("\n")
		 .append("Model Edges:\n")
		 .append("=============\n\n");

	for (int from : model_edges.keySet()) {
		for (int to : model_edges.get(from)) {
			model.append(printEdge(from, to, output));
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