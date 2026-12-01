public String extract(Term graph) {
	StringBuilder dot = new StringBuilder("graph {\n");
	Map<Term, Integer> nodeIds = new HashMap<Term, Integer>();

	Term weightsTerm = graph.get(GraphTerm.Weights);
	Term labelsTerm = graph.get(GraphTerm.Labels);
	SetTerm weights = weightsTerm == null ? null : weightsTerm.asSet();
	SetTerm labels = labelsTerm == null ? null : labelsTerm.asSet();
	Term attributes = graph.get(GraphTerm.Attributes);

	int nodeId = 0;
	for (Term node : graph.get(GraphTerm.Nodes).asCollection()) {
		nodeId++;
		nodeIds.put(node, nodeId);

		Term nodeAttributes = attributes == null ? null : attributes.get(node);
		Term position = nodeAttributes == null ? null : nodeAttributes.get(Term.sym("pos"));
		Term labelAttribute = nodeAttributes == null ? null : nodeAttributes.get(Term.sym("label"));
		Term shape = nodeAttributes == null ? null : nodeAttributes.get(Term.sym("shape"));

		String label = node.toString();
		if (labelAttribute != null) {
			label = CommonTerm.NIL.equals(labelAttribute) ? "" : labelAttribute.toString();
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

	for (Term edge : graph.get(GraphTerm.Edges).asCollection()) {
		ListTerm endpoints = Term.list(edge.getSetCopy());
		StringBuilder edgeLabel = new StringBuilder();

		SetTerm[] annotations = { weights, labels };
		for (SetTerm annotation : annotations) {
			Term value = annotation == null ? null : annotation.get(edge);
			if (value != null) {
				if (edgeLabel.length() > 0) {
					edgeLabel.append(", ");
				}
				edgeLabel.append(value);
			}
		}

		dot.append("  n").append(nodeIds.get(endpoints.get(0)))
				.append(" -- n").append(nodeIds.get(endpoints.get(1)));

		if (edgeLabel.length() > 0) {
			dot.append("[label=\"").append(edgeLabel).append("\"]");
		}

		dot.append(";\n");
	}

	return dot.append('}').toString();
}