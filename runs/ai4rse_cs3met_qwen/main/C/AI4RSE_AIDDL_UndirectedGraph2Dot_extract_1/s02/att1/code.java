public String extract( Term G ) {
		StringBuilder sB = new StringBuilder();
		sB.append("graph {\n");
		Map<Term, Integer> nodeMap = new HashMap<>();
		int next_free = 0;
		
		SetTerm weights = getWeights(G);
		SetTerm labels = getLabels(G);
		Term attributes = G.get(GraphTerm.Attributes);
		
		appendNodes(sB, G, attributes, nodeMap, next_free);
		appendEdges(sB, G, nodeMap, weights, labels);
		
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

	private void appendNodes(StringBuilder sB, Term G, Term attributes, Map<Term, Integer> nodeMap, int next_free) {
		for (Term u : G.get(GraphTerm.Nodes).asCollection()) {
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
		String label = u.toString();
		
		if (node_atts != null && node_atts.asCollection().containsKey(Term.sym("label"))) {
			Term labelTerm = node_atts.get(Term.sym("label"));
			if (labelTerm.equals(CommonTerm.NIL)) {
				label = "";
			} else {
				label = labelTerm.toString();
			}
		}
		
		return label;
	}

	private void appendEdges(StringBuilder sB, Term G, Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels) {
		for (Term e : G.get(GraphTerm.Edges).asCollection()) {
			ListTerm L = Term.list(e.getSetCopy());
			Term source = L.get(0);
			Term dest = L.get(1);
			
			String config = buildEdgeConfig(e, weights, labels);
			
			sB.append(String.format("  n%d -- n%d%s;\n", 
				nodeMap.get(source), nodeMap.get(dest), config));
		}
	}

	private String buildEdgeConfig(Term e, SetTerm weights, SetTerm labels) {
		String labelStr = buildEdgeLabel(e, weights, labels);
		String config = "";
		
		if (!labelStr.isEmpty()) {
			config = String.format("[label=\"%s\"]", labelStr);
		}
		
		return config;
	}

	private String buildEdgeLabel(Term e, SetTerm weights, SetTerm labels) {
		StringBuilder labelStr = new StringBuilder();
		
		if (weights != null) {
			Term weight = weights.get(e);
			if (weight != null) {
				labelStr.append(weight.toString());
			}
		}
		
		if (labels != null) {
			Term label = labels.get(e);
			if (label != null) {
				if (labelStr.length() > 0) {
					labelStr.append(", ");
				}
				labelStr.append(label.toString());
			}
		}
		
		return labelStr.toString();
	}