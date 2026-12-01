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

	private void processNodes(Term G, Term attributes, Map<Term, Integer> nodeMap, StringBuilder sB, int next_free) {
		for (Term u : G.get(GraphTerm.Nodes).asCollection()) {
			Term node_atts = attributes.get(u);
			nodeMap.put(u, (++next_free));
			
			NodeInfo nodeInfo = buildNodeInfo(u, node_atts);
			sB.append(String.format("  n%d [label=\"%s\"%s];\n", next_free, nodeInfo.label, nodeInfo.additional));
		}
	}

	private NodeInfo buildNodeInfo(Term node, Term attributes) {
		String additional = buildAdditionalAttributes(attributes);
		String label = getNodeLabel(node, attributes);
		return new NodeInfo(label, additional);
	}

	private String buildAdditionalAttributes(Term attributes) {
		StringBuilder additional = new StringBuilder();
		
		if (attributes != null && attributes.asCollection().containsKey(Term.sym("pos"))) {
			Term pos = attributes.get(Term.sym("pos"));
			additional.append(String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue()));
		}
		
		if (attributes != null && attributes.asCollection().containsKey(Term.sym("shape"))) {
			additional.append(String.format(", shape=\"%s\"", attributes.get(Term.sym("shape")).toString()));
		}
		
		return additional.toString();
	}

	private String getNodeLabel(Term node, Term attributes) {
		String label = node.toString();
		
		if (attributes != null && attributes.asCollection().containsKey(Term.sym("label"))) {
			Term labelTerm = attributes.get(Term.sym("label"));
			if (labelTerm.equals(CommonTerm.NIL)) {
				label = "";
			} else {
				label = labelTerm.toString();
			}
		}
		
		return label;
	}

	private void processEdges(Term G, Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels, StringBuilder sB) {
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

	private static class NodeInfo {
		final String label;
		final String additional;
		
		NodeInfo(String label, String additional) {
			this.label = label;
			this.additional = additional;
		}
	}