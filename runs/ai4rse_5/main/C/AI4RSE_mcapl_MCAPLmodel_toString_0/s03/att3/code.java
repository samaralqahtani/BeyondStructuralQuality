@Override
public String toString() {
	Map<String, OutputFormat> targetFormats = new HashMap<>();
	targetFormats.put("spin", OutputFormat.Promela);
	targetFormats.put("prism", OutputFormat.Prism);
	output = targetFormats.getOrDefault(
			config.getProperty("ajpf.target_modelchecker"), output);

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

private String renderPrismModel() {
	higheststatenum = states_by_num.size() - 1;
	ModelState initialState = states_by_num.get(0);

	String initialProperties = props.stream()
			.map(property -> convertPropForSpin(property.toString())
					+ ": bool init "
					+ initialState.getProps().contains(property)
					+ ";\n")
			.collect(java.util.stream.Collectors.joining());

	String transitions = states_by_num.values().stream()
			.filter(state -> model_edges.get(state.getNum()) != null)
			.map(state -> {
				int from = state.getNum();
				String edges = model_edges.get(from).stream()
						.map(to -> {
							ModelState destination = states_by_num.get(to);
							String updates = props.stream()
									.map(property -> " & ("
											+ convertPropForSpin(property.toString())
											+ "'= "
											+ destination.getProps().contains(property)
											+ ")")
									.collect(java.util.stream.Collectors.joining());
							return printEdge(from, to, OutputFormat.Prism) + updates;
						})
						.collect(java.util.stream.Collectors.joining(" + "));

				return "[] state = " + from + " -> " + edges + ";\n";
			})
			.collect(java.util.stream.Collectors.joining());

	return "dtmc\n\n module jpfModel\n"
			+ "state : [0 .." + higheststatenum + "] init 0;\n"
			+ initialProperties
			+ transitions
			+ "endmodule";
}

private String renderPromelaModel() {
	String propertyDeclaration = props.stream()
			.map(property -> convertPropForSpin(property.toString()))
			.collect(java.util.stream.Collectors.joining(
					", ", props.isEmpty() ? "" : "bool ", "\n\n"));

	String states = states_by_num.values().stream()
			.map(state -> {
				String assignments = props.stream()
						.map(property -> "\t"
								+ convertPropForSpin(property.toString())
								+ " = "
								+ state.getProps().contains(property)
								+ ";\n")
						.collect(java.util.stream.Collectors.joining());

				Set<Integer> destinations = model_edges.get(state.getNum());
				if (destinations == null) {
					return promelaStateName(state.getNum())
							+ ":\n"
							+ assignments
							+ "\tprintf(\"end state\\n\");\n";
				}

				int transitionStyle = Math.min(destinations.size(), 2);
				String[] openings = {"", "", "\tif\n"};
				String[] prefixes = {"\t", "\t", "\t:: "};
				String[] closings = {"", "", "\tfi;\n"};

				String transitions = destinations.stream()
						.map(destination -> prefixes[transitionStyle]
								+ "goto "
								+ promelaStateName(destination)
								+ ";\n")
						.collect(java.util.stream.Collectors.joining());

				return promelaStateName(state.getNum())
						+ ":\n"
						+ assignments
						+ openings[transitionStyle]
						+ transitions
						+ closings[transitionStyle];
			})
			.collect(java.util.stream.Collectors.joining());

	return propertyDeclaration
			+ "active proctype JPFModel()\n"
			+ "{\n"
			+ states
			+ "}";
}

private String renderDefaultModel() {
	String states = states_by_num.values().stream()
			.map(state -> state.toVerboseString()
					+ "\n"
					+ props.stream()
							.map(property -> "\t"
									+ property
									+ " = "
									+ state.getProps().contains(property)
									+ ";\n")
							.collect(java.util.stream.Collectors.joining()))
			.collect(java.util.stream.Collectors.joining());

	String edges = model_edges.entrySet().stream()
			.flatMap(entry -> entry.getValue().stream()
					.map(destination -> printEdge(
							entry.getKey(),
							destination,
							OutputFormat.Default)))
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

private String promelaStateName(int stateNumber) {
	return stateNumber < 0
			? "end_state" + Math.abs(stateNumber)
			: "state" + stateNumber;
}