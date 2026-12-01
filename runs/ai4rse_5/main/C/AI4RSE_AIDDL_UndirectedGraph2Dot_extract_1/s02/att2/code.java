public String extract(Term graph) {
	StringBuilder dot = new StringBuilder("graph {\n");
	Map<Term, Integer> nodeIds = new HashMap<>();

	Term weightsTerm = graph.get(GraphTerm.Weights);
	SetTerm weights = weightsTerm == null ? null : weightsTerm.asSet();

	Term labelsTerm = graph.get(GraphTerm.Labels);
	SetTerm labels = labelsTerm == null ? null : labelsTerm.asSet();

	Term attributes = graph.get(GraphTerm.Attributes);
	for (Term node : graph.get(GraphTerm.Nodes).asCollection()) {
		int nodeId = nodeIds.size() + 1;
		nodeIds.put(node, nodeId);
		appendNode(dot, nodeId, node, attributes == null ? null : attributes.get(node));
	}

	for (Term edge : graph.get(GraphTerm.Edges).asCollection()) {
		appendEdge(dot, edge, nodeIds, weights, labels);
	}

	return dot.append('}').toString();
}

private void appendNode(
		StringBuilder dot,
		int nodeId,
		Term node,
		Term attributes) {

	Term position = null;
	Term labelAttribute = null;
	Term shape = null;

	if (attributes != null) {
		position = attributes.get(Term.sym("pos"));
		labelAttribute = attributes.get(Term.sym("label"));
		shape = attributes.get(Term.sym("shape"));
	}

	String label = node.toString();
	if (CommonTerm.NIL.equals(labelAttribute)) {
		label = "";
	} else if (labelAttribute != null) {
		label = labelAttribute.toString();
	}

	dot.append("  n").append(nodeId)
			.append(" [label=\"").append(label).append('"');

	if (position != null) {
		dot.append(", pos=\"")
				.append(position.get(0).getIntValue())
				.append(',')
				.append(position.get(1).getIntValue())
				.append("!\"");
	}

	if (shape != null) {
		dot.append(", shape=\"").append(shape).append('"');
	}

	dot.append("];\n");
}

private void appendEdge(
		StringBuilder dot,
		Term edge,
		Map<Term, Integer> nodeIds,
		SetTerm weights,
		SetTerm labels) {

	ListTerm endpoints = Term.list(edge.getSetCopy());
	StringBuilder edgeLabel = new StringBuilder();

	for (SetTerm values : new SetTerm[] { weights, labels }) {
		if (values == null) {
			continue;
		}

		Term value = values.get(edge);
		if (value != null) {
			edgeLabel.append(", ").append(value);
		}
	}

	dot.append("  n").append(nodeIds.get(endpoints.get(0)))
			.append(" -- n").append(nodeIds.get(endpoints.get(1)));

	if (edgeLabel.length() > 0) {
		dot.append("[label=\"").append(edgeLabel.substring(2)).append("\"]");
	}

	dot.append(";\n");
}