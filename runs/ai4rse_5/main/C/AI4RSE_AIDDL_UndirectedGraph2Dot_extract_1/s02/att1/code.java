public String extract(Term graph) {
	StringBuilder dot = new StringBuilder("graph {\n");
	Map<Term, Integer> nodeMap = new HashMap<>();

	SetTerm weights = getOptionalSet(graph, GraphTerm.Weights);
	SetTerm labels = getOptionalSet(graph, GraphTerm.Labels);
	Term attributes = graph.get(GraphTerm.Attributes);

	for (Term node : graph.get(GraphTerm.Nodes).asCollection()) {
		int nodeId = nodeMap.size() + 1;
		nodeMap.put(node, nodeId);
		appendNode(dot, nodeId, node, attributes.get(node));
	}

	for (Term edge : graph.get(GraphTerm.Edges).asCollection()) {
		appendEdge(dot, edge, nodeMap, weights, labels);
	}

	return dot.append("}").toString();
}

private SetTerm getOptionalSet(Term graph, Term key) {
	if (!graph.asTuple().containsKey(key)) {
		return null;
	}
	return graph.get(key).asSet();
}

private void appendNode(StringBuilder dot, int nodeId, Term node, Term attributes) {
	String label = getNodeLabel(node, attributes);
	StringBuilder configuration = new StringBuilder();

	appendPosition(configuration, attributes);
	appendShape(configuration, attributes);

	dot.append(String.format(
			"  n%d [label=\"%s\"%s];\n",
			nodeId,
			label,
			configuration));
}

private String getNodeLabel(Term node, Term attributes) {
	Term label = getAttribute(attributes, "label");
	if (label == null) {
		return node.toString();
	}
	return label.equals(CommonTerm.NIL) ? "" : label.toString();
}

private void appendPosition(StringBuilder configuration, Term attributes) {
	Term position = getAttribute(attributes, "pos");
	if (position == null) {
		return;
	}

	configuration.append(String.format(
			", pos=\"%d,%d!\"",
			position.get(0).getIntValue(),
			position.get(1).getIntValue()));
}

private void appendShape(StringBuilder configuration, Term attributes) {
	Term shape = getAttribute(attributes, "shape");
	if (shape != null) {
		configuration.append(String.format(", shape=\"%s\"", shape));
	}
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

private void appendEdge(
		StringBuilder dot,
		Term edge,
		Map<Term, Integer> nodeMap,
		SetTerm weights,
		SetTerm labels) {

	ListTerm nodes = Term.list(edge.getSetCopy());
	Term source = nodes.get(0);
	Term destination = nodes.get(1);
	String configuration = createEdgeConfiguration(edge, weights, labels);

	dot.append(String.format(
			"  n%d -- n%d%s;\n",
			nodeMap.get(source),
			nodeMap.get(destination),
			configuration));
}

private String createEdgeConfiguration(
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

private void appendEdgeLabel(StringBuilder label, SetTerm values, Term edge) {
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