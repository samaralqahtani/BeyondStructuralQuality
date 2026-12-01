public String extract( Term G ) {
		StringBuilder sB = new StringBuilder();
		sB.append("graph {\n");
		Map<Term, Integer> nodeMap = new HashMap<>();
		int next_free = 0;
		
		SetTerm weights = getWeights(G);
		SetTerm labels = getLabels(G);
		Term attributes = G.get(GraphTerm.Attributes);
		
		extractNodes(G, sB, nodeMap, attributes, next_free);
		extractEdges(G, sB, nodeMap, weights, labels);
		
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

	private void extractNodes(Term G, StringBuilder sB, Map<Term, Integer> nodeMap, Term attributes, int next_free) {
		for (Term u : G.get(GraphTerm.Nodes).asCollection()) {
			next_free++;
			nodeMap.put(u, next_free);
			
			NodeInfo nodeInfo = buildNodeInfo(u, attributes, next_free);
			sB.append(String.format("  n%d [label=\"%s\"%s];\n", next_free, nodeInfo.label, nodeInfo.additional));
		}
	}

	private NodeInfo buildNodeInfo(Term node, Term attributes, int nodeId) {
		String additional = "";
		String label = node.toString();
		
		Term node_atts = attributes.get(node);
		if (node_atts != null) {
			if (node_atts.asCollection().containsKey(Term.sym("pos"))) {
				Term pos = node_atts.get(Term.sym("pos"));
				additional += String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue());
			}
			
			if (node_atts.asCollection().containsKey(Term.sym("label"))) {
				Term labelTerm = node_atts.get(Term.sym("label"));
				if (labelTerm.equals(CommonTerm.NIL)) {
					label = "";
				} else {
					label = labelTerm.toString();
				}
			}
			
			if (node_atts.asCollection().containsKey(Term.sym("shape"))) {
				additional += String.format(", shape=\"%s\"", node_atts.get(Term.sym("shape")).toString());
			}
		}
		
		return new NodeInfo(label, additional);
	}

	private void extractEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels) {
		for (Term e : G.get(GraphTerm.Edges).asCollection()) {
			ListTerm edgeList = Term.list(e.getSetCopy());
			Term source = edgeList.get(0);
			Term dest = edgeList.get(1);
			
			String config = buildEdgeConfig(e, weights, labels);
			sB.append(String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(dest), config));
		}
	}

	private String buildEdgeConfig(Term edge, SetTerm weights, SetTerm labels) {
		String labelStr = buildEdgeLabel(edge, weights, labels);
		String config = "";
		
		if (!labelStr.isEmpty()) {
			config += String.format("label=\"%s\"", labelStr);
		}
		
		if (!config.isEmpty()) {
			config = "[" + config + "]";
		}
		
		return config;
	}

	private String buildEdgeLabel(Term edge, SetTerm weights, SetTerm labels) {
		String labelStr = "";
		
		if (weights != null) {
			Term weight = weights.get(edge);
			if (weight != null) {
				labelStr += weight.toString();
			}
		}
		
		if (labels != null) {
			Term label = labels.get(edge);
			if (label != null) {
				if (!labelStr.isEmpty()) {
					labelStr += ", ";
				}
				labelStr += label.toString();
			}
		}
		
		return labelStr;
	}

	private static class NodeInfo {
		final String label;
		final String additional;
		
		NodeInfo(String label, String additional) {
			this.label = label;
			this.additional = additional;
		}
	}