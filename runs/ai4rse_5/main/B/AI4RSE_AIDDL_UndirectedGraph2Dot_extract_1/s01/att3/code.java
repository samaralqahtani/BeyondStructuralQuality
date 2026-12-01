public String extract(Term graph) {
	StringBuilder dot = new StringBuilder("graph {\n");
	Map<Term, Integer> nodeIds = new HashMap<Term, Integer>();

	appendNodes(graph, dot, nodeIds);
	appendEdges(graph, dot, nodeIds);

	return dot.append('}').toString();
}

private void appendNodes(
		Term graph,
		StringBuilder dot,
		Map<Term, Integer> nodeIds) {

	Term attributes = graph.get(GraphTerm.Attributes);
	int nodeId = 0;

	for (Term node : graph.get(GraphTerm.Nodes).asCollection()) {
		nodeId++;
		nodeIds.put(node, nodeId);
		appendNode(dot, nodeId, node, attributes.get(node));
	}
}

private void appendNode(
		StringBuilder dot,
		int nodeId,
		Term node,
		Term attributes) {

	Term label = getAttribute(attributes, "label");
	Term position = getAttribute(attributes, "pos");
	Term shape = getAttribute(attributes, "shape");

	dot.append("  n").append(nodeId)
		.append(" [label=\"").append(formatLabel(node, label)).append('"');

	appendPosition(dot, position);
	appendShape(dot, shape);

	dot.append("];\n");
}

private String formatLabel(Term node, Term label) {
	if (label == null) {
		return node.toString();
	}
	return CommonTerm.NIL.equals(label) ? "" : label.toString();
}

private Term getAttribute(Term attributes, String name) {
	return attributes == null ? null : attributes.get(Term.sym(name));
}

private void appendPosition(StringBuilder dot, Term position) {
	if (position != null) {
		dot.append(", pos=\"")
			.append(position.get(0).getIntValue())
			.append(',')
			.append(position.get(1).getIntValue())
			.append("!\"");
	}
}

private void appendShape(StringBuilder dot, Term shape) {
	if (shape != null) {
		dot.append(", shape=\"").append(shape).append('"');
	}
}

private void appendEdges(
		Term graph,
		StringBuilder dot,
		Map<Term, Integer> nodeIds) {

	SetTerm weights = getOptionalSet(graph, GraphTerm.Weights);
	SetTerm labels = getOptionalSet(graph, GraphTerm.Labels);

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

	dot.append("  n").append(nodeIds.get(endpoints.get(0)))
		.append(" -- n").append(nodeIds.get(endpoints.get(1)));

	appendEdgeLabel(dot, edge, weights, labels);
	dot.append(";\n");
}

private void appendEdgeLabel(
		StringBuilder dot,
		Term edge,
		SetTerm weights,
		SetTerm labels) {

	StringBuilder label = new StringBuilder();
	appendLabelPart(label, getValue(weights, edge));
	appendLabelPart(label, getValue(labels, edge));

	if (label.length() > 0) {
		dot.append("[label=\"").append(label).append("\"]");
	}
}

private void appendLabelPart(StringBuilder label, Term value) {
	if (value != null) {
		if (label.length() > 0) {
			label.append(", ");
		}
		label.append(value);
	}
}

private Term getValue(SetTerm values, Term key) {
	return values == null ? null : values.get(key);
}

private SetTerm getOptionalSet(Term graph, Term key) {
	Term value = graph.get(key);
	return value == null ? null : value.asSet();
}