public String toString() {
		 if (config.containsKey("ajpf.target_modelchecker")) {
			 if (config.getProperty("ajpf.target_modelchecker").equals("spin")) {
			 	output = OutputFormat.Promela;
			 } else if (config.getProperty("ajpf.target_modelchecker").equals("prism")) {
				 output = OutputFormat.Prism;
			 }
		 }

		String s = "";
		switch (output) {
			case Prism:	
				s += generatePrismModel();
				break;
			
			case Promela:
				s += generatePromelaModel();
				break;
				
			case Default:
				s += generateDefaultModel();
		}
		return s;
		
	}

	private String generatePrismModel() {
		StringBuilder s = new StringBuilder();
		s.append("dtmc\n\n module jpfModel\n");
		s.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
		
		higheststatenum = states_by_num.size() - 1;

		if (!props.isEmpty()) {
			ModelState init = states_by_num.get(0);
			for (Proposition p: props) {
				String pstring = convertPropForSpin(p.toString());
				if (init.getProps().contains(p)) {
					s.append(pstring).append(": bool init true;\n");
				} else {
					s.append(pstring).append(": bool init false;\n");
				}
			}
		}
		
		
		for (ModelState state: states_by_num.values()) {
			int num = state.getNum();
			
			Set<Integer> edges = model_edges.get(num);
			if (edges != null) {
				s.append("[] state = ").append(num).append(" -> ");
				boolean initialedge = true;
				for (int to: edges) {
					if (! initialedge ) {
						s.append(" + ");
					} else {
						initialedge = false;
					}
					s.append(printEdge(num, to, output));
					for (Proposition p: props) {
						ModelState tostate = states_by_num.get(to);
						String pstring = convertPropForSpin(p.toString());
						if (tostate.getProps().contains(p)) {
							s.append(" & (").append(pstring).append("'= true)");
						} else {
							s.append(" & (").append(pstring).append("'= false)");
						}
					}
				}
				s.append(";\n");
			}
		}
		
		s.append("endmodule");
		return s.toString();
	}

	private String generatePromelaModel() {
		StringBuilder s = new StringBuilder();
		HashMap<Proposition, String> propstringhash = new HashMap<Proposition, String>();
		
		if (!props.isEmpty()) {
			s.append("bool ");
			int i = 1;
			for (Proposition p: props) {
				String pstring = convertPropForSpin(p.toString());
				s.append(pstring);
				if (i < props.size()) {
					s.append(", ");
					i++;
				}
				propstringhash.put(p, pstring);
			}
			s.append("\n\n");
		}
						
		s.append("active proctype JPFModel()\n");
		s.append("{\n");
		
		for (ModelState state: states_by_num.values()) {
			int num = state.getNum();
			appendStateLabel(s, num);
			s.append(":\n");
			
			Set<Integer> edges = model_edges.get(num);
			appendPropositions(s, state, propstringhash);
			appendTransitions(s, edges);
		}
		s.append("}");
		return s.toString();
	}

	private void appendStateLabel(StringBuilder s, int num) {
		if (num < 0) {
			s.append("end_state").append(Math.abs(num));
		} else {
			s.append("state").append(num);
		}
	}

	private void appendPropositions(StringBuilder s, ModelState state, HashMap<Proposition, String> propstringhash) {
		for (Proposition p: props) {
			String pstring = propstringhash.get(p);
			s.append("\t").append(pstring).append(" = ");
			if (state.getProps().contains(p)) {
				s.append("true;\n");
			} else {
				s.append("false;\n");
			}
		}
	}

	private void appendTransitions(StringBuilder s, Set<Integer> edges) {
		if (edges == null) {
			s.append("\tprintf(\"end state\\n\");\n");
			return;
		}
		
		if (edges.size() > 1) {
			s.append("\tif\n");
			for (int to: edges) {
				s.append("\t:: goto ");
				appendTargetState(s, to);
				s.append(";\n");
			}
			s.append("\tfi;\n");
		} else {
			for (int to: edges) {
				s.append("\tgoto ");
				appendTargetState(s, to);
				s.append(";\n");
			}
		}
	}

	private void appendTargetState(StringBuilder s, int to) {
		if (to < 0) {
			s.append("end_state").append(Math.abs(to));
		} else {
			s.append("state").append(to);
		}
	}

	private String generateDefaultModel() {
		StringBuilder s = new StringBuilder();
		s.append("MODEL PRODUCED BY AJPF\n");
		s.append("Model States:\n");
		s.append("=============\n\n");
		
		for (ModelState state: states_by_num.values()) {
			s.append(state.toVerboseString()).append("\n");
			for (Proposition p: props) {
				String pstring = p.toString();
				s.append("\t").append(pstring).append(" = ");
				if (state.getProps().contains(p)) {
					s.append("true;\n");
				} else {
					s.append("false;\n");
				}
			}
		}

		s.append("\n");
		s.append("Model Edges:\n");
		s.append("=============\n\n");
		
		for (int from : model_edges.keySet()) {
			for (int to : model_edges.get(from)) {
				s.append(printEdge(from, to, output));
			}
		}
		
		return s.toString();
	}