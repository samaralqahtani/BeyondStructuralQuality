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
		StringBuilder sb = new StringBuilder();
		sb.append("dtmc\n\n module jpfModel\n");
		sb.append("state : [0 ..").append(states_by_num.size() - 1).append("] init 0;\n");
		higheststatenum = states_by_num.size() - 1;

		if (!props.isEmpty()) {
			ModelState init = states_by_num.get(0);
			for (Proposition p: props) {
				String pstring = convertPropForSpin(p.toString());
				if (init.getProps().contains(p)) {
					sb.append(pstring).append(": bool init true;\n");
				} else {
					sb.append(pstring).append(": bool init false;\n");
				}
			}
		}
		
		for (ModelState state: states_by_num.values()) {
			int num = state.getNum();
			Set<Integer> edges = model_edges.get(num);
			if (edges != null) {
				sb.append("[] state = ").append(num).append(" -> ");
				boolean initialedge = true;
				for (int to: edges) {
					if (!initialedge) {
						sb.append(" + ");
					} else {
						initialedge = false;
					}
					sb.append(printEdge(num, to, output));
					for (Proposition p: props) {
						ModelState tostate = states_by_num.get(to);
						String pstring = convertPropForSpin(p.toString());
						if (tostate.getProps().contains(p)) {
							sb.append(" & (").append(pstring).append("'= true)");
						} else {
							sb.append(" & (").append(pstring).append("'= false)");
						}
					}
				}
				sb.append(";\n");
			}
		}
		
		sb.append("endmodule");
		return sb.toString();
	}

	private String generatePromelaModel() {
		StringBuilder sb = new StringBuilder();
		HashMap<Proposition, String> propstringhash = new HashMap<Proposition, String>();
		
		if (!props.isEmpty()) {
			sb.append("bool ");
			int i = 1;
			for (Proposition p: props) {
				String pstring = convertPropForSpin(p.toString());
				sb.append(pstring);
				if (i < props.size()) {
					sb.append(", ");
					i++;
				}
				propstringhash.put(p, pstring);
			}
			sb.append("\n\n");
		}
						
		sb.append("active proctype JPFModel()\n{\n");
		
		for (ModelState state: states_by_num.values()) {
			int num = state.getNum();
			// Creating state numbers for end states.
			if (num < 0) {
				sb.append("end_state").append(Math.abs(num));
			} else {
				sb.append("state").append(num);
			}
			sb.append(":\n");
			
			Set<Integer> edges = model_edges.get(num);
			for (Proposition p: props) {
				String pstring = propstringhash.get(p);
				sb.append("\t").append(pstring).append(" = ");
				if (state.getProps().contains(p)) {
					sb.append("true;\n");
				} else {
					sb.append("false;\n");
				}
			}
			
			if (edges != null) {
				if (edges.size() > 1) {
					sb.append("\tif\n");
					for (int to: edges) {
						if (to < 0) {
							sb.append("\t:: goto end_state").append(Math.abs(to)).append(";\n");
						} else {
							sb.append("\t:: goto state").append(to).append(";\n");
						}
					}
					sb.append("\tfi;\n");
				} else {
					for (int to: edges) {
						if (to < 0) {
							sb.append("\tgoto end_state").append(Math.abs(to)).append(";\n");
						} else {
							sb.append("\tgoto state").append(to).append(";\n");
						}
					}
				}
			} else {
				sb.append("\tprintf(\"end state\\n\");\n");
			}
		}
		sb.append("}");
		return sb.toString();
	}

	private String generateDefaultModel() {
		StringBuilder sb = new StringBuilder();
		sb.append("MODEL PRODUCED BY AJPF\n");
		sb.append("Model States:\n");
		sb.append("=============\n\n");
		
		for (ModelState state: states_by_num.values()) {
			sb.append(state.toVerboseString()).append("\n");
			for (Proposition p: props) {
				String pstring = p.toString();
				sb.append("\t").append(pstring).append(" = ");
				if (state.getProps().contains(p)) {
					sb.append("true;\n");
				} else {
					sb.append("false;\n");
				}
			}
		}

		sb.append("\n");
		sb.append("Model Edges:\n");
		sb.append("=============\n\n");
		
		for (int from : model_edges.keySet()) {
			for (int to : model_edges.get(from)) {
				sb.append(printEdge(from, to, output));
			}
		}
		
		return sb.toString();
	}