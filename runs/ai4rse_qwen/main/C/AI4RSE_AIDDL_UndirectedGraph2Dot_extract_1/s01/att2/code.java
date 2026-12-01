public String extract(Term G) {
	StringBuilder sB = new StringBuilder();
	sB.append("graph {\n");
	
	Map<Term, Integer> nodeMap = buildNodeMap(G, sB);
	buildEdges(G, sB, nodeMap);
	
	sB.append("}");
	return sB.toString();
}

private Map<Term, Integer> buildNodeMap(Term G, StringBuilder sB) {
	Map<Term, Integer> nodeMap = new HashMap<>();
	int nextFree = 0;
	
	Term attributes = G.get(GraphTerm.Attributes);
	
	for (Term u : G.get(GraphTerm.Nodes).asCollection()) {
		nextFree++;
		nodeMap.put(u, nextFree);
		buildNode(sB, u, attributes, nextFree);
	}
	
	return nodeMap;
}

private void buildNode(StringBuilder sB, Term node, Term attributes, int nodeId) {
	Term nodeAtts = attributes.get(node);
	
	String additional = buildNodeAttributes(nodeAtts);
	String label = getNodeLabel(node, nodeAtts);
	
	sB.append(String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additional));
}

private String buildNodeAttributes(Term nodeAtts) {
	StringBuilder additional = new StringBuilder();
	
	if (nodeAtts != null) {
		if (nodeAtts.asCollection().containsKey(Term.sym("pos"))) {
			Term pos = nodeAtts.get(Term.sym("pos")); 
			additional.append(String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue()));
		}
		
		if (nodeAtts.asCollection().containsKey(Term.sym("shape"))) {
			additional.append(String.format(", shape=\"%s\"", nodeAtts.get(Term.sym("shape")).toString()));
		}
	}
	
	return additional.toString();
}

private String getNodeLabel(Term node, Term nodeAtts) {
	String label = node.toString();
	
	if (nodeAtts != null && nodeAtts.asCollection().containsKey(Term.sym("label"))) {
		Term labelTerm = nodeAtts.get(Term.sym("label"));
		if (labelTerm.equals(CommonTerm.NIL)) {
			return "";
		}
		return labelTerm.toString();
	}
	
	return label;
}

private void buildEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap) {
	SetTerm weights = getOptionalSet(G, GraphTerm.Weights);
	SetTerm labels = getOptionalSet(G, GraphTerm.Labels);
	
	for (Term e : G.get(GraphTerm.Edges).asCollection()) {
		ListTerm edgeNodes = Term.list(e.getSetCopy());
		Term source = edgeNodes.get(0);
		Term dest = edgeNodes.get(1);
		
		String config = buildEdgeConfig(weights, labels, e);
		
		sB.append(String.format("  n%d -- n%d%s;\n", 
				nodeMap.get(source), nodeMap.get(dest), config));
	}
}

private SetTerm getOptionalSet(Term G, Term key) {
	return G.asTuple().containsKey(key) ? G.get(key).asSet() : null;
}

private String buildEdgeConfig(SetTerm weights, SetTerm labels, Term edge) {
	String labelStr = buildEdgeLabel(weights, labels, edge);
	
	if (labelStr.isEmpty()) {
		return "";
	}
	
	return "[" + String.format("label=\"%s\"", labelStr) + "]";
}

private String buildEdgeLabel(SetTerm weights, SetTerm labels, Term edge) {
	StringBuilder labelStr = new StringBuilder();
	
	if (weights != null) {
		Term weight = weights.get(edge);
		if (weight != null) {
			labelStr.append(weight.toString());
		}
	}
	
	if (labels != null) {
		Term label = labels.get(edge);
		if (label != null) {
			if (labelStr.length() > 0) {
				labelStr.append(", ");
			}
			labelStr.append(label.toString());
		}
	}
	
	return labelStr.toString();
}