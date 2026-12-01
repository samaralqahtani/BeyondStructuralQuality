public String extract(Term graph) {
	StringBuilder dot = new StringBuilder("graph {\n");
	Map<Term, Integer> nodeIds = new HashMap<Term, Integer>();

	SetTerm weights = getOptionalSet(graph, GraphTerm.Weights);
	SetTerm labels = getOptionalSet(graph, GraphTerm.Labels);
	Term attributes = graph.get(GraphTerm.Attributes);

	addNodes(dot, graph, attributes, nodeIds);
	addEdges(dot, graph, weights, labels, nodeIds);

	return dot.append("}").toString();
}

private SetTerm getOptionalSet(Term graph, Term key) {
	if (!graph.asTuple().containsKey(key)) {
		return null;
	}
	return graph.get(key).asSet();
}

private void addNodes(
		StringBuilder dot,
		Term graph,
		Term attributes,
		Map<Term, Integer> nodeIds) {

	int nextId = 1;
	for (Term node : graph.get(GraphTerm.Nodes).asCollection()) {
		Term nodeAttributes = attributes.get(node);
		nodeIds.put(node, nextId);

		String label = getNodeLabel(node, nodeAttributes);
		String additionalAttributes = getNodeAttributes(nodeAttributes);

		dot.append("  n")
			.append(nextId)
			.append(" [label=\"")
			.append(label)
			.append("\"")
			.append(additionalAttributes)
			.append("];\n");

		nextId++;
	}
}

private String getNodeLabel(Term node, Term attributes) {
	Term label = getAttribute(attributes, "label");
	if (label == null) {
		return node.toString();
	}
	return label.equals(CommonTerm.NIL) ? "" : label.toString();
}

private String getNodeAttributes(Term attributes) {
	StringBuilder result = new StringBuilder();

	Term position = getAttribute(attributes, "pos");
	if (position != null) {
		result.append(", pos=\"")
			.append(position.get(0).getIntValue())
			.append(",")
			.append(position.get(1).getIntValue())
			.append("!\"");
	}

	Term shape = getAttribute(attributes, "shape");
	if (shape != null) {
		result.append(", shape=\"")
			.append(shape)
			.append("\"");
	}

	return result.toString();
}

private Term getAttribute(Term attributes, String name) {
	if (attributes == null) {
		return null;
	}

	Term key = Term.sym(name);
	return attributes.asCollection().containsKey(key)
			? attributes.get(key)
			: null;
}

private void addEdges(
		StringBuilder dot,
		Term graph,
		SetTerm weights,
		SetTerm labels,
		Map<Term, Integer> nodeIds) {

	for (Term edge : graph.get(GraphTerm.Edges).asCollection()) {
		ListTerm endpoints = Term.list(edge.getSetCopy());
		Term source = endpoints.get(0);
		Term destination = endpoints.get(1);

		dot.append("  n")
			.append(nodeIds.get(source))
			.append(" -- n")
			.append(nodeIds.get(destination))
			.append(getEdgeConfiguration(edge, weights, labels))
			.append(";\n");
	}
}

private String getEdgeConfiguration(
		Term edge,
		SetTerm weights,
		SetTerm labels) {

	StringBuilder label = new StringBuilder();
	appendLabelValue(label, getValue(weights, edge));
	appendLabelValue(label, getValue(labels, edge));

	if (label.length() == 0) {
		return "";
	}
	return "[label=\"" + label + "\"]";
}

private Term getValue(SetTerm values, Term key) {
	return values == null ? null : values.get(key);
}

private void appendLabelValue(StringBuilder label, Term value) {
	if (value == null) {
		return;
	}
	if (label.length() > 0) {
		label.append(", ");
	}
	label.append(value);
}