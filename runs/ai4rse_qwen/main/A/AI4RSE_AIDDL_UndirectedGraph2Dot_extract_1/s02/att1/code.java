public String extract(Term G) {
		StringBuilder sB = new StringBuilder();
		sB.append("graph {\n");
		
		Map<Term, Integer> nodeMap = new HashMap<>();
		int nextFree = 0;
		
		SetTerm weights = getWeights(G);
		SetTerm labels = getLabels(G);
		Term attributes = G.get(GraphTerm.Attributes);
		
		processNodes(G, attributes, nodeMap, sB, nextFree);
		processEdges(G, nodeMap, weights, labels, sB);
		
		sB.append("}");
		return sB.toString();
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
	
	private void processNodes(Term G, Term attributes, Map<Term, Integer> nodeMap, 
							  StringBuilder sB, int nextFree) {
		for (Term u : G.get(GraphTerm.Nodes).asCollection()) {
			Term nodeAtts = attributes.get(u);
			int nodeId = nextFree + 1;
			nodeMap.put(u, nodeId);
			
			NodeInfo nodeInfo = buildNodeInfo(u, nodeAtts);
			sB.append(formatNode(nodeId, nodeInfo));
		}
	}
	
	private NodeInfo buildNodeInfo(Term node, Term nodeAtts) {
		NodeInfo info = new NodeInfo();
		info.label = node.toString();
		
		if (nodeAtts != null) {
			if (nodeAtts.asCollection().containsKey(Term.sym("pos"))) {
				Term pos = nodeAtts.get(Term.sym("pos"));
				info.position = String.format("%d,%d!", pos.get(0).getIntValue(), pos.get(1).getIntValue());
			}
			
			if (nodeAtts.asCollection().containsKey(Term.sym("label"))) {
				Term labelTerm = nodeAtts.get(Term.sym("label"));
				if (labelTerm.equals(CommonTerm.NIL)) {
					info.label = "";
				} else {
					info.label = labelTerm.toString();
				}
			}
			
			if (nodeAtts.asCollection().containsKey(Term.sym("shape"))) {
				info.shape = nodeAtts.get(Term.sym("shape")).toString();
			}
		}
		
		return info;
	}
	
	private String formatNode(int nodeId, NodeInfo info) {
		StringBuilder additional = new StringBuilder();
		
		if (info.position != null) {
			additional.append(String.format(", pos=\"%s\"", info.position));
		}
		
		if (info.shape != null) {
			additional.append(String.format(", shape=\"%s\"", info.shape));
		}
		
		return String.format("  n%d [label=\"%s\"%s];\n", nodeId, info.label, additional.toString());
	}
	
	private void processEdges(Term G, Map<Term, Integer> nodeMap, SetTerm weights, 
							  SetTerm labels, StringBuilder sB) {
		for (Term e : G.get(GraphTerm.Edges).asCollection()) {
			ListTerm edgeList = Term.list(e.getSetCopy());
			Term source = edgeList.get(0);
			Term dest = edgeList.get(1);
			
			String edgeConfig = buildEdgeConfig(e, weights, labels);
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
			return String.format("[label=\"%s\"]", labelBuilder.toString());
		}
		
		return "";
	}
	
	private static class NodeInfo {
		String label;
		String position;
		String shape;
	}