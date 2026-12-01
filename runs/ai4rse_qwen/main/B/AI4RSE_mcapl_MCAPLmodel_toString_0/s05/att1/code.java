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
		String s = "dtmc\n\n module jpfModel\n";
		
		s += "state : [0 .." + (states_by_num.size() - 1) + "] init 0;\n";
		
		higheststatenum = states_by_num.size() - 1;

		if (!props.isEmpty()) {
			ModelState init = states_by_num.get(0);
			for (Proposition p: props) {
				String pstring = convertPropForSpin(p.toString());
				if (init.getProps().contains(p)) {
					s += pstring + ": bool init true;\n";
				} else {
					s += pstring + ": bool init false;\n";
				}
			}
		}
		
		
		for (ModelState state: states_by_num.values()) {
			int num = state.getNum();
			
			Set<Integer> edges = model_edges.get(num);
			if (edges != null) {
				s += "[] state = " + num + " -> ";
				boolean initialedge = true;
				for (int to: edges) {
					if (! initialedge ) {
						s += " + ";
					} else {
						initialedge = false;
					}
					s += printEdge(num, to, output);
					for (Proposition p: props) {
						ModelState tostate = states_by_num.get(to);
						String pstring = convertPropForSpin(p.toString());
						if (tostate.getProps().contains(p)) {
							s += " & (" + pstring + "'= true)";
						} else {
							s += " & (" + pstring + "'= false)";
						}
					}
				}
				s += ";\n";
			}
		}
		
		s += "endmodule";
		return s;
	}

	private String generatePromelaModel() {
		String s = "";
		// We need to declare all the properties as booleans at the top of the
		// Spin model.
		HashMap<Proposition, String> propstringhash = new HashMap<Proposition, String>();
		if (!props.isEmpty()) {
			s+="bool ";
			int i = 1;
			for (Proposition p: props) {
				String pstring = convertPropForSpin(p.toString());
				s += pstring;
				if (i < props.size()) {
					s += ", ";
					i++;
				}
				propstringhash.put(p, pstring);
			}
			s += "\n\n";
		}
						
		// Now we convert our model to a JPF proctype.
		s += "active proctype JPFModel()\n";
		s += "{\n";
		
		for (ModelState state: states_by_num.values()) {
			int num = state.getNum();
			// Creating state numbers for end states.
			if (num < 0) {
				s += "end_state" + Math.abs(num);
			} else {
				s += "state" + num;
			}
			s += ":\n";
			Set<Integer> edges = model_edges.get(num);
			for (Proposition p: props) {
				// String pstring = convertPropForSpin(p.toString());
				String pstring = propstringhash.get(p);
				s+="\t" + pstring + " = ";
				if (state.getProps().contains(p)) {
					s += "true;\n";
				} else {
					s += "false;\n";
				}
			}
			if (edges != null) {
				if (edges.size() > 1) {
					s += "\tif\n";
					for (int to: edges) {
						if (to < 0) {
							s += "\t:: goto end_state" + Math.abs(to) + ";\n";
						} else {
							s += "\t:: goto state" + to + ";\n";
						}
					}
					s += "\tfi;\n";
				} else {
					for (int to: edges) {
						if (to < 0) {
							s += "\tgoto end_state" + Math.abs(to) + ";\n";
						} else {
							s += "\tgoto state" + to + ";\n";
						}
					}
				}
			} else {
				s += "\tprintf(\"end state\\n\");\n";
			}
		}
		s += "}";
		return s;
	}

	private String generateDefaultModel() {
		String s = "MODEL PRODUCED BY AJPF\n";
		s += "Model States:\n";
		s += "=============\n\n";
		for (ModelState state: states_by_num.values()) {
			s += state.toVerboseString();
			s += "\n";
			for (Proposition p: props) {
				String pstring = p.toString();
				s+="\t" + pstring + " = ";
				if (state.getProps().contains(p)) {
					s += "true;\n";
				} else {
					s += "false;\n";
				}
			}
		}

		s += "\n";
		s += "Model Edges:\n";
		s += "=============\n\n";
		for (int from : model_edges.keySet()) {
			for (int to : model_edges.get(from)) {
				s += printEdge(from, to, output);
			}
		}
		return s;
	}