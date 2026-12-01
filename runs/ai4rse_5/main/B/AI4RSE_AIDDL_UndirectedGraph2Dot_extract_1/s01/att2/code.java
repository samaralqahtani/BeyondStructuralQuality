public String extract(Term graph) {
	StringBuilder dot = new StringBuilder("graph {\n");
	Map<Term, Integer> nodeIds = new HashMap<Term, Integer>();

	appendNodes(dot, graph, nodeIds);
	appendEdges(dot, graph, nodeIds);

	return dot.append("}").toString();
}

private void appendNodes(
		StringBuilder dot,
		Term graph,
		Map<Term, Integer> nodeIds) {

	Term attributes = graph.get(GraphTerm.Attributes);
	int nodeId = 0;

	for (Term node : graph.get(GraphTerm.Nodes).asCollection()) {
		nodeIds.put(node, ++nodeId);
		appendNode(dot, nodeId, node, attributes.get(node));
	}
}

private void appendNode(
		StringBuilder dot,
		int nodeId,
		Term node,
		Term attributes) {

	dot.append("  n")
		.append(nodeId)
		.append(" [label=\"")
		.append(nodeLabel(node, attribute(attributes, "label")))
		.append("\"")
		.append(positionConfiguration(attribute(attributes, "pos")))
		.append(shapeConfiguration(attribute(attributes, "shape")))
		.append("];\n");
}

private String nodeLabel(Term node, Term label) {
	if (label == null) {
		return node.toString();
	}
	return CommonTerm.NIL.equals(label) ? "" : label.toString();
}

private Term attribute(Term attributes, String name) {
	return attributes == null ? null : attributes.get(Term.sym(name));
}

private String positionConfiguration(Term position) {
	return position == null
			? ""
			: ", pos=\"" + position.get(0).getIntValue()
					+ "," + position.get(1).getIntValue() + "!\"";
}

private String shapeConfiguration(Term shape) {
	return shape == null ? "" : ", shape=\"" + shape + "\"";
}

private void appendEdges(
		StringBuilder dot,
		Term graph,
		Map<Term, Integer> nodeIds) {

	SetTerm weights = optionalSet(graph, GraphTerm.Weights);
	SetTerm labels = optionalSet(graph, GraphTerm.Labels);

	for (Term edge : graph.get(GraphTerm.Edges).asCollection()) {
		appendEdge(dot, edge, nodeIds, weights, labels);
	}
}

private void appendEdge(
		StringBuilder dot,
		Term edge,
		Map<Term, Integer> nodeIds,
		SetTerm weights,
		SetTerm labels) {

	ListTerm endpoints = Term.list(edge.getSetCopy());

	dot.append("  n")
		.append(nodeIds.get(endpoints.get(0)))
		.append(" -- n")
		.append(nodeIds.get(endpoints.get(1)))
		.append(edgeConfiguration(edge, weights, labels))
		.append(";\n");
}

private String edgeConfiguration(
		Term edge,
		SetTerm weights,
		SetTerm labels) {

	StringBuilder label = new StringBuilder();
	appendLabelValue(label, valueFor(weights, edge));
	appendLabelValue(label, valueFor(labels, edge));

	return label.length() == 0 ? "" : "[label=\"" + label + "\"]";
}

private void appendLabelValue(StringBuilder label, Term value) {
	if (value == null) {
		return;
	}

	label.append(label.length() == 0 ? "" : ", ");
	label.append(value);
}

private Term valueFor(SetTerm values, Term key) {
	return values == null ? null : values.get(key);
}

private SetTerm optionalSet(Term graph, Term key) {
	Term value = graph.get(key);
	return value == null ? null : value.asSet();
}