public String extract( Term G ) {
		StringBuilder sB = new StringBuilder();
		sB.append("graph {\n");
		Map<Term, Integer> nodeMap = new HashMap<>();
		int next_free = 0;
		
		SetTerm weights = null; 
		if ( G.asTuple().containsKey(GraphTerm.Weights) ) {
			weights = G.get(GraphTerm.Weights).asSet();
		}
		SetTerm labels = null; 
		if ( G.asTuple().containsKey(GraphTerm.Labels) ) {
			labels = G.get(GraphTerm.Labels).asSet();
		}
		
		Term attributes = G.get(GraphTerm.Attributes);
		
		for ( Term u : G.get(GraphTerm.Nodes).asCollection() ) {
			Term node_atts = attributes.get(u);
			nodeMap.put(u, (++next_free));
			
			String additional = "";
			if ( node_atts != null && node_atts.asCollection().containsKey(Term.sym("pos")))  {
				Term pos = node_atts.get(Term.sym("pos")); 
				additional += String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue());
			}
			String label = u.toString();
			if ( node_atts != null && node_atts.asCollection().containsKey(Term.sym("label")))  {
				if ( node_atts.get(Term.sym("label")).equals(CommonTerm.NIL) ) {
					label = "";
				} else {
					label = node_atts.get(Term.sym("label")).toString();
				}
			}
			
			if ( node_atts != null && node_atts.asCollection().containsKey(Term.sym("shape")))  {
				additional += String.format(", shape=\"%s\"", node_atts.get(Term.sym("shape")).toString() );
			}			
			
			sB.append(String.format("  n%d [label=\"%s\"%s];\n", next_free, label, additional));
		}
		for ( Term e : G.get(GraphTerm.Edges).asCollection() ) {
			ListTerm L = Term.list(e.getSetCopy());
			
			Term source = L.get(0);
			Term dest = L.get(1);
			
			StringBuilder configBuilder = new StringBuilder();
			String labelStr = buildEdgeLabel(e, weights, labels);
			
			if ( !labelStr.isEmpty() ) {
				configBuilder.append(String.format("label=\"%s\"", labelStr));
			}
			
			String config = "";
			if ( configBuilder.length() > 0 ) {
				config = "[" + configBuilder.toString() + "]";
			}
			
			sB.append( String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(dest), config));
		}
		sB.append("}");
				
		return sB.toString();
	}
	
	private String buildEdgeLabel(Term edge, SetTerm weights, SetTerm labels) {
		StringBuilder labelBuilder = new StringBuilder();
		
		if ( weights != null ) {
			Term weight = weights.get(edge);
			if ( weight != null ) {
				labelBuilder.append(weight.toString());
			}
		}
		if ( labels != null ) {
			Term label = labels.get(edge);
			if ( label != null ) {
				if ( labelBuilder.length() > 0 ) {
					labelBuilder.append(", ");
				}
				labelBuilder.append(label.toString());
			}
		}
		return labelBuilder.toString();
	}