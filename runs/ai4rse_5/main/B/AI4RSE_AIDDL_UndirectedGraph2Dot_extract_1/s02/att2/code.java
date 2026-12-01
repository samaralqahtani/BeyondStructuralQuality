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
			.append(getNodeLabel(node, attributes))
			.append("\"");

	appendPosition(dot, getAttribute(attributes, "pos"));
	appendShape(dot, getAttribute(attributes, "shape"));

	dot.append("];\n");
}

private String getNodeLabel(Term node, Term attributes) {
	Term label = getAttribute(attributes, "label");

	return java.util.Optional.ofNullable(label)
			.map(value -> CommonTerm.NIL.equals(value) ? "" : value.toString())
			.orElse(node.toString());
}

private Term getAttribute(Term attributes, String name) {
	return java.util.Optional.ofNullable(attributes)
			.map(value -> value.get(Term.sym(name)))
			.orElse(null);
}

private void appendPosition(StringBuilder dot, Term position) {
	java.util.Optional.ofNullable(position).ifPresent(value ->
			dot.append(", pos=\"")
					.append(value.get(0).getIntValue())
					.append(",")
					.append(value.get(1).getIntValue())
					.append("!\""));
}

private void appendShape(StringBuilder dot, Term shape) {
	java.util.Optional.ofNullable(shape).ifPresent(value ->
			dot.append(", shape=\"")
					.append(value)
					.append("\""));
}

private void appendEdges(
		StringBuilder dot,
		Term graph,
		Map<Term, Integer> nodeIds) {

	SetTerm weights = getOptionalSet(graph, GraphTerm.Weights);
	SetTerm labels = getOptionalSet(graph, GraphTerm.Labels);

	for (Term edge : graph.get(GraphTerm.Edges).asCollection()) {
		Term endpoints = Term.list(edge.getSetCopy());

		dot.append("  n")
				.append(nodeIds.get(endpoints.get(0)))
				.append(" -- n")
				.append(nodeIds.get(endpoints.get(1)))
				.append(getEdgeConfiguration(edge, weights, labels))
				.append(";\n");
	}
}

private SetTerm getOptionalSet(Term graph, Term key) {
	return java.util.Optional.ofNullable(graph.get(key))
			.map(Term::asSet)
			.orElse(null);
}

private String getEdgeConfiguration(
		Term edge,
		SetTerm weights,
		SetTerm labels) {

	return java.util.stream.Stream.of(weights, labels)
			.filter(java.util.Objects::nonNull)
			.map(values -> values.get(edge))
			.filter(java.util.Objects::nonNull)
			.map(Term::toString)
			.reduce((left, right) -> left + ", " + right)
			.map(label -> "[label=\"" + label + "\"]")
			.orElse("");
}