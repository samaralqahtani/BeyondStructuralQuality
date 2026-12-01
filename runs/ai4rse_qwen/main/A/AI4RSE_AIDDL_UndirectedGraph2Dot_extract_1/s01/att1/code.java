public String extract( Term G ) {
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
		
		for ( Term u : G.get(GraphTerm.Nodes).asCollection() ) {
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
				additional.append(String.format(", pos=\"%d,%d!\"", 
					pos.get(0).getIntValue(), pos.get(1).getIntValue()));
			}
			
			if (nodeAtts.asCollection().containsKey(Term.sym("shape"))) {
				additional.append(String.format(", shape=\"%s\"", 
					nodeAtts.get(Term.sym("shape")).toString()));
			}
		}
		
		return additional.toString();
	}
	
	private String getNodeLabel(Term node, Term nodeAtts) {
		String label = node.toString();
		
		if (nodeAtts != null && nodeAtts.asCollection().containsKey(Term.sym("label"))) {
			Term labelTerm = nodeAtts.get(Term.sym("label"));
			if (labelTerm.equals(CommonTerm.NIL)) {
				label = "";
			} else {
				label = labelTerm.toString();
			}
		}
		
		return label;
	}
	
	private void buildEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap) {
		SetTerm weights = getWeights(G);
		SetTerm labels = getLabels(G);
		
		for (Term e : G.get(GraphTerm.Edges).asCollection()) {
			buildEdge(sB, e, weights, labels, nodeMap);
		}
	}
	
	private SetTerm getWeights(Term G) {
		if (G.asTuple().containsKey(GraphTerm.Weights)) {
			return G.get(GraphTerm.Weights).asSet();
		}
		return null;
	}
	
	private SetTerm getLabels(Term G) {
		if (G.asTuple().containsKey(GraphTerm.Labels)) {
			return G.get(GraphTerm.Labels).asSet();
		}
		return null;
	}
	
	private void buildEdge(StringBuilder sB, Term edge, SetTerm weights, SetTerm labels, Map<Term, Integer> nodeMap) {
		ListTerm edgeNodes = Term.list(edge.getSetCopy());
		Term source = edgeNodes.get(0);
		Term dest = edgeNodes.get(1);
		
		String labelStr = buildEdgeLabel(edge, weights, labels);
		String config = buildEdgeConfig(labelStr);
		
		sB.append(String.format("  n%d -- n%d%s;\n", 
			nodeMap.get(source), nodeMap.get(dest), config));
	}
	
	private String buildEdgeLabel(Term edge, SetTerm weights, SetTerm labels) {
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
	
	private String buildEdgeConfig(String labelStr) {
		String config = "";
		
		if (!labelStr.isEmpty()) {
			config = String.format("[label=\"%s\"]", labelStr);
		}
		
		return config;
	}