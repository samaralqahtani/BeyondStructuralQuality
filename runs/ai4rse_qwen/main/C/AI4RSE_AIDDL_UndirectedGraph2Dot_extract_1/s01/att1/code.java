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
		int next_free = 0;
		
		Term attributes = G.get(GraphTerm.Attributes);
		
		for ( Term u : G.get(GraphTerm.Nodes).asCollection() ) {
			next_free++;
			nodeMap.put(u, next_free);
			buildNode(sB, u, attributes, next_free);
		}
		
		return nodeMap;
	}
	
	private void buildNode(StringBuilder sB, Term node, Term attributes, int nodeId) {
		Term node_atts = attributes.get(node);
		
		String additional = buildNodeAttributes(node_atts);
		String label = getNodeLabel(node, node_atts);
		
		sB.append(String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additional));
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
	
	private String getNodeLabel(Term node, Term node_atts) {
		String label = node.toString();
		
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
	
	private void buildEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap) {
		SetTerm weights = getWeights(G);
		SetTerm labels = getLabels(G);
		
		for (Term e : G.get(GraphTerm.Edges).asCollection()) {
			ListTerm edgeNodes = Term.list(e.getSetCopy());
			Term source = edgeNodes.get(0);
			Term dest = edgeNodes.get(1);
			
			String config = buildEdgeConfig(weights, labels, e);
			
			sB.append(String.format("  n%d -- n%d%s;\n", 
					nodeMap.get(source), nodeMap.get(dest), config));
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
	
	private String buildEdgeConfig(SetTerm weights, SetTerm labels, Term edge) {
		String labelStr = buildEdgeLabel(weights, labels, edge);
		String config = "";
		
		if (!labelStr.isEmpty()) {
			config += String.format("label=\"%s\"", labelStr);
		}
		
		if (!config.isEmpty()) {
			config = "[" + config + "]";
		}
		
		return config;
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