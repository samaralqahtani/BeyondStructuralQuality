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
		
		for (Term u : G.get(GraphTerm.Nodes).asCollection()) {
			nextFree++;
			nodeMap.put(u, nextFree);
			sB.append(buildNodeLine(u, attributes, nextFree));
		}
		
		return nodeMap;
	}
	
	private String buildNodeLine(Term node, Term attributes, int nodeId) {
		Term nodeAtts = attributes.get(node);
		StringBuilder additional = new StringBuilder();
		String label = getNodeLabel(node, nodeAtts);
		
		appendPositionAttribute(nodeAtts, additional);
		appendShapeAttribute(nodeAtts, additional);
		
		return String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additional.toString());
	}
	
	private String getNodeLabel(Term node, Term nodeAtts) {
		if (nodeAtts != null && nodeAtts.asCollection().containsKey(Term.sym("label"))) {
			Term labelTerm = nodeAtts.get(Term.sym("label"));
			if (labelTerm.equals(CommonTerm.NIL)) {
				return "";
			} else {
				return labelTerm.toString();
			}
		}
		return node.toString();
	}
	
	private void appendPositionAttribute(Term nodeAtts, StringBuilder additional) {
		if (nodeAtts != null && nodeAtts.asCollection().containsKey(Term.sym("pos"))) {
			Term pos = nodeAtts.get(Term.sym("pos"));
			additional.append(String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue()));
		}
	}
	
	private void appendShapeAttribute(Term nodeAtts, StringBuilder additional) {
		if (nodeAtts != null && nodeAtts.asCollection().containsKey(Term.sym("shape"))) {
			additional.append(String.format(", shape=\"%s\"", nodeAtts.get(Term.sym("shape")).toString()));
		}
	}
	
	private void buildEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap) {
		SetTerm weights = getSetFromGraph(G, GraphTerm.Weights);
		SetTerm labels = getSetFromGraph(G, GraphTerm.Labels);
		
		for (Term e : G.get(GraphTerm.Edges).asCollection()) {
			ListTerm edgeNodes = Term.list(e.getSetCopy());
			Term source = edgeNodes.get(0);
			Term dest = edgeNodes.get(1);
			
			String config = buildEdgeConfig(e, weights, labels);
			sB.append(String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(dest), config));
		}
	}
	
	private SetTerm getSetFromGraph(Term G, Term key) {
		return G.asTuple().containsKey(key) ? G.get(key).asSet() : null;
	}
	
	private String buildEdgeConfig(Term edge, SetTerm weights, SetTerm labels) {
		String labelStr = buildEdgeLabel(edge, weights, labels);
		String config = "";
		
		if (!labelStr.isEmpty()) {
			config = String.format("[label=\"%s\"]", labelStr);
		}
		
		return config;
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