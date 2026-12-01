public String toString() {
	configureOutputFormat();
	StringBuilder sb = new StringBuilder();
	
	switch (output) {
		case Prism:	
			generatePrismModel(sb);
			break;
		case Promela:
			generatePromelaModel(sb);
			break;
		case Default:
			generateDefaultModel(sb);
			break;
	}
	
	return sb.toString();
}

private void configureOutputFormat() {
	if (config.containsKey("ajpf.target_modelchecker")) {
		String checker = config.getProperty("ajpf.target_modelchecker");
		if ("spin".equals(checker)) {
			output = OutputFormat.Promela;
		} else if ("prism".equals(checker)) {
			output = OutputFormat.Prism;
		}
	}
}

private void generatePrismModel(StringBuilder sb) {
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
		generatePrismStateTransitions(sb, state);
	}
	sb.append("endmodule");
}

private void generatePrismStateTransitions(StringBuilder sb, ModelState state) {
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
			appendPropositionUpdates(sb, to);
		}
		sb.append(";\n");
	}
}

private void appendPropositionUpdates(StringBuilder sb, int toStateNum) {
	ModelState toState = states_by_num.get(toStateNum);
	for (Proposition p: props) {
		String pstring = convertPropForSpin(p.toString());
		if (toState.getProps().contains(p)) {
			sb.append(" & (").append(pstring).append("'= true)");
		} else {
			sb.append(" & (").append(pstring).append("'= false)");
		}
	}
}

private void generatePromelaModel(StringBuilder sb) {
	HashMap<Proposition, String> propstringhash = new HashMap<>();
	if (!props.isEmpty()) {
		buildPropositionDeclarations(sb, propstringhash);
	}

	sb.append("active proctype JPFModel()\n{\n");
	for (ModelState state: states_by_num.values()) {
		generatePromelaState(sb, state, propstringhash);
	}
	sb.append("}");
}

private void buildPropositionDeclarations(StringBuilder sb, HashMap<Proposition, String> propstringhash) {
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

private void generatePromelaState(StringBuilder sb, ModelState state, HashMap<Proposition, String> propstringhash) {
	int num = state.getNum();
	appendStateLabel(sb, num);
	sb.append(":\n");
	
	for (Proposition p: props) {
		String pstring = propstringhash.get(p);
		sb.append("\t").append(pstring).append(" = ");
		if (state.getProps().contains(p)) {
			sb.append("true;\n");
		} else {
			sb.append("false;\n");
		}
	}
	
	generateStateTransitions(sb, num);
}

private void generateStateTransitions(StringBuilder sb, int stateNum) {
	Set<Integer> edges = model_edges.get(stateNum);
	if (edges != null) {
		if (edges.size() > 1) {
			sb.append("\tif\n");
			for (int to: edges) {
				sb.append("\t:: goto ");
				appendStateLabel(sb, to);
				sb.append(";\n");
			}
			sb.append("\tfi;\n");
		} else {
			for (int to: edges) {
				sb.append("\tgoto ");
				appendStateLabel(sb, to);
				sb.append(";\n");
			}
		}
	} else {
		sb.append("\tprintf(\"end state\\n\");\n");
	}
}

private void appendStateLabel(StringBuilder sb, int stateNum) {
	if (stateNum < 0) {
		sb.append("end_state").append(Math.abs(stateNum));
	} else {
		sb.append("state").append(stateNum);
	}
}

private void generateDefaultModel(StringBuilder sb) {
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
}