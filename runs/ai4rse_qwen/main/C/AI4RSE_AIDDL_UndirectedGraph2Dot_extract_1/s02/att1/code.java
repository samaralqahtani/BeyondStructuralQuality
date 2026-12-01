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
		
		SetTerm labels = G.asTuple().containsKey(GraphTerm.Labels) ? 
			G.get(GraphTerm.Labels).asSet() : null;
			
		Term attributes = G.get(GraphTerm.Attributes);
		
		for (Term u : G.get(GraphTerm.Nodes).asCollection()) {
			nextFree++;
			nodeMap.put(u, nextFree);
			
			NodeInfo nodeInfo = createNodeInfo(u, attributes, labels);
			sB.append(String.format("  n%d [label=\"%s\"%s];\n", 
				nextFree, nodeInfo.label, nodeInfo.additionalAttributes));
		}
		
		return nodeMap;
	}
	
	private NodeInfo createNodeInfo(Term node, Term attributes, SetTerm labels) {
		String label = node.toString();
		StringBuilder additional = new StringBuilder();
		
		Term nodeAtts = attributes.get(node);
		if (nodeAtts == null) {
			return new NodeInfo(label, "");
		}
		
		if (nodeAtts.asCollection().containsKey(Term.sym("pos"))) {
			Term pos = nodeAtts.get(Term.sym("pos"));
			additional.append(String.format(", pos=\"%d,%d!\"", 
				pos.get(0).getIntValue(), pos.get(1).getIntValue()));
		}
		
		if (nodeAtts.asCollection().containsKey(Term.sym("label"))) {
			Term labelTerm = nodeAtts.get(Term.sym("label"));
			if (labelTerm.equals(CommonTerm.NIL)) {
				label = "";
			} else {
				label = labelTerm.toString();
			}
		}
		
		if (nodeAtts.asCollection().containsKey(Term.sym("shape"))) {
			additional.append(String.format(", shape=\"%s\"", 
				nodeAtts.get(Term.sym("shape")).toString()));
		}
		
		return new NodeInfo(label, additional.toString());
	}
	
	private void buildEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap) {
		SetTerm weights = G.asTuple().containsKey(GraphTerm.Weights) ? 
			G.get(GraphTerm.Weights).asSet() : null;
		SetTerm edgeLabels = G.asTuple().containsKey(GraphTerm.Labels) ? 
			G.get(GraphTerm.Labels).asSet() : null;
			
		for (Term e : G.get(GraphTerm.Edges).asCollection()) {
			ListTerm edgeList = Term.list(e.getSetCopy());
			Term source = edgeList.get(0);
			Term dest = edgeList.get(1);
			
			String edgeConfig = buildEdgeConfig(e, weights, edgeLabels);
			
			sB.append(String.format("  n%d -- n%d%s;\n", 
				nodeMap.get(source), nodeMap.get(dest), edgeConfig));
		}
	}
	
	private String buildEdgeConfig(Term edge, SetTerm weights, SetTerm labels) {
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
		
		if (labelBuilder.length() > 0) {
			return String.format(" [label=\"%s\"]", labelBuilder.toString());
		}
		
		return "";
	}
	
	private static class NodeInfo {
		final String label;
		final String additionalAttributes;
		
		NodeInfo(String label, String additionalAttributes) {
			this.label = label;
			this.additionalAttributes = additionalAttributes;
		}
	}