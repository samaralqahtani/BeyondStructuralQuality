public String extract( Term G ) {
	StringBuilder sB = new StringBuilder();
	sB.append("graph {\n");
	Map<Term, Integer> nodeMap = new HashMap<>();
	int next_free = 0;
	
	SetTerm weights = getWeights(G);
	SetTerm labels = getLabels(G);
	Term attributes = G.get(GraphTerm.Attributes);
	
	processNodes(G, attributes, nodeMap, sB, next_free);
	processEdges(G, nodeMap, weights, labels, sB);
	
	sB.append("}");
	return sB.toString();
}

private SetTerm getWeights(Term G) {
	return G.asTuple().containsKey(GraphTerm.Weights) ? G.get(GraphTerm.Weights).asSet() : null;
}

private SetTerm getLabels(Term G) {
	return G.asTuple().containsKey(GraphTerm.Labels) ? G.get(GraphTerm.Labels).asSet() : null;
}

private void processNodes(Term G, Term attributes, Map<Term, Integer> nodeMap, StringBuilder sB, int next_free) {
	for ( Term u : G.get(GraphTerm.Nodes).asCollection() ) {
		Term node_atts = attributes.get(u);
		int nodeId = ++next_free;
		nodeMap.put(u, nodeId);
		
		String additional = buildNodeAttributes(node_atts);
		String label = getNodeLabel(u, node_atts);
		
		sB.append(String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additional));
	}
}

private String buildNodeAttributes(Term node_atts) {
	StringBuilder additional = new StringBuilder();
	
	if (node_atts != null) {
		if (node_atts.asCollection().containsKey(Term.sym("pos"))) {
			Term pos = node_atts.get(Term.sym("pos")); 
			additional.append(String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue()));
		}
		
		if (node_atts.asCollection().containsKey(Term.sym("shape"))) {
			additional.append(String.format(", shape=\"%s\"", node_atts.get(Term.sym("shape")).toString()));
		}
	}
	
	return additional.toString();
}

private String getNodeLabel(Term u, Term node_atts) {
	if (node_atts != null && node_atts.asCollection().containsKey(Term.sym("label"))) {
		Term labelTerm = node_atts.get(Term.sym("label"));
		return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
	}
	return u.toString();
}

private void processEdges(Term G, Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels, StringBuilder sB) {
	for ( Term e : G.get(GraphTerm.Edges).asCollection() ) {
		ListTerm L = Term.list(e.getSetCopy());
		Term source = L.get(0);
		Term dest = L.get(1);
		
		String config = buildEdgeConfig(e, weights, labels);
		sB.append(String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(dest), config));
	}
}

private String buildEdgeConfig(Term edge, SetTerm weights, SetTerm labels) {
	String labelStr = buildEdgeLabel(edge, weights, labels);
	if (!labelStr.isEmpty()) {
		return String.format("[label=\"%s\"]", labelStr);
	}
	return "";
}

private String buildEdgeLabel(Term edge, SetTerm weights, SetTerm labels) {
	StringBuilder labelBuilder = new StringBuilder();
	
	if (weights != null) {
		Term weight = weights.get(edge);
		if (weight != null) {
			labelBuilder.append(weight.toString());
		}
	}
	
	if (labels != null) {
		Term label = labels.get(edge);
		if (label != null) {
			if (labelBuilder.length() > 0) {
				labelBuilder.append(", ");
			}
			labelBuilder.append(label.toString());
		}
	}
	
	return labelBuilder.toString();
}