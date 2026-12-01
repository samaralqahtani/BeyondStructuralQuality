public String extract(Term graph) {
	StringBuilder dot = new StringBuilder("graph {\n");
	Map<Term, Integer> nodeMap = new HashMap<Term, Integer>();

	SetTerm weights = getOptionalSet(graph, GraphTerm.Weights);
	SetTerm labels = getOptionalSet(graph, GraphTerm.Labels);
	Term attributes = graph.get(GraphTerm.Attributes);

	appendNodes(dot, graph, attributes, nodeMap);
	appendEdges(dot, graph, weights, labels, nodeMap);

	return dot.append("}").toString();
}

private SetTerm getOptionalSet(Term graph, Term key) {
	return graph.asTuple().containsKey(key) ? graph.get(key).asSet() : null;
}

private void appendNodes(
		StringBuilder dot,
		Term graph,
		Term attributes,
		Map<Term, Integer> nodeMap) {

	int nodeId = 0;
	for (Term node : graph.get(GraphTerm.Nodes).asCollection()) {
		nodeId++;
		nodeMap.put(node, nodeId);

		Term nodeAttributes = attributes.get(node);
		dot.append("  n")
			.append(nodeId)
			.append(" [label=\"")
			.append(getNodeLabel(node, nodeAttributes))
			.append("\"")
			.append(getNodeConfiguration(nodeAttributes))
			.append("];\n");
	}
}

private String getNodeLabel(Term node, Term attributes) {
	Term label = getAttribute(attributes, "label");
	if (label == null) {
		return node.toString();
	}
	return label.equals(CommonTerm.NIL) ? "" : label.toString();
}

private String getNodeConfiguration(Term attributes) {
	StringBuilder configuration = new StringBuilder();

	Term position = getAttribute(attributes, "pos");
	if (position != null) {
		configuration.append(", pos=\"")
			.append(position.get(0).getIntValue())
			.append(",")
			.append(position.get(1).getIntValue())
			.append("!\"");
	}

	Term shape = getAttribute(attributes, "shape");
	if (shape != null) {
		configuration.append(", shape=\"")
			.append(shape)
			.append("\"");
	}

	return configuration.toString();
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

private void appendEdges(
		StringBuilder dot,
		Term graph,
		SetTerm weights,
		SetTerm labels,
		Map<Term, Integer> nodeMap) {

	for (Term edge : graph.get(GraphTerm.Edges).asCollection()) {
		ListTerm endpoints = Term.list(edge.getSetCopy());
		Term source = endpoints.get(0);
		Term destination = endpoints.get(1);

		dot.append("  n")
			.append(nodeMap.get(source))
			.append(" -- n")
			.append(nodeMap.get(destination))
			.append(getEdgeConfiguration(edge, weights, labels))
			.append(";\n");
	}
}

private String getEdgeConfiguration(Term edge, SetTerm weights, SetTerm labels) {
	String label = buildEdgeLabel(edge, weights, labels);
	return label.isEmpty() ? "" : "[label=\"" + label + "\"]";
}

private String buildEdgeLabel(Term edge, SetTerm weights, SetTerm labels) {
	StringBuilder label = new StringBuilder();
	appendEdgeLabel(label, getValue(weights, edge));
	appendEdgeLabel(label, getValue(labels, edge));
	return label.toString();
}

private Term getValue(SetTerm values, Term key) {
	return values == null ? null : values.get(key);
}

private void appendEdgeLabel(StringBuilder label, Term value) {
	if (value == null) {
		return;
	}
	if (label.length() > 0) {
		label.append(", ");
	}
	label.append(value);
}