public String extract(Term graph) {
	StringBuilder dot = new StringBuilder("graph {\n");
	Map<Term, Integer> nodeMap = new HashMap<>();

	SetTerm weights = getOptionalSet(graph, GraphTerm.Weights);
	SetTerm labels = getOptionalSet(graph, GraphTerm.Labels);
	Term attributes = graph.get(GraphTerm.Attributes);

	appendNodes(dot, graph, attributes, nodeMap);
	appendEdges(dot, graph, weights, labels, nodeMap);

	return dot.append("}").toString();
}

private SetTerm getOptionalSet(Term graph, Term key) {
	if (!graph.asTuple().containsKey(key)) {
		return null;
	}
	return graph.get(key).asSet();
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
		appendNode(dot, nodeId, node, attributes.get(node));
	}
}

private void appendNode(
		StringBuilder dot,
		int nodeId,
		Term node,
		Term nodeAttributes) {

	String label = getNodeLabel(node, nodeAttributes);
	String additionalAttributes = getNodeAttributes(nodeAttributes);

	dot.append("  n")
			.append(nodeId)
			.append(" [label=\"")
			.append(label)
			.append("\"")
			.append(additionalAttributes)
			.append("];\n");
}

private String getNodeLabel(Term node, Term nodeAttributes) {
	Term label = getAttribute(nodeAttributes, "label");
	if (label == null) {
		return node.toString();
	}
	return label.equals(CommonTerm.NIL) ? "" : label.toString();
}

private String getNodeAttributes(Term nodeAttributes) {
	StringBuilder attributes = new StringBuilder();

	Term position = getAttribute(nodeAttributes, "pos");
	if (position != null) {
		attributes.append(", pos=\"")
				.append(position.get(0).getIntValue())
				.append(",")
				.append(position.get(1).getIntValue())
				.append("!\"");
	}

	Term shape = getAttribute(nodeAttributes, "shape");
	if (shape != null) {
		attributes.append(", shape=\"")
				.append(shape)
				.append("\"");
	}

	return attributes.toString();
}

private Term getAttribute(Term attributes, String name) {
	if (attributes == null) {
		return null;
	}

	Term key = Term.sym(name);
	if (!attributes.asCollection().containsKey(key)) {
		return null;
	}
	return attributes.get(key);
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

private String getEdgeConfiguration(
		Term edge,
		SetTerm weights,
		SetTerm labels) {

	StringBuilder label = new StringBuilder();
	appendEdgeLabel(label, weights, edge);
	appendEdgeLabel(label, labels, edge);

	if (label.length() == 0) {
		return "";
	}
	return "[label=\"" + label + "\"]";
}

private void appendEdgeLabel(
		StringBuilder label,
		SetTerm values,
		Term edge) {

	if (values == null) {
		return;
	}

	Term value = values.get(edge);
	if (value == null) {
		return;
	}

	if (label.length() > 0) {
		label.append(", ");
	}
	label.append(value);
}