@Override
public String toString() {
    updateOutputFormat();

    switch (output) {
        case Prism:
            return buildPrismModel();
        case Promela:
            return buildPromelaModel();
        case Default:
        default:
            return buildDefaultModel();
    }
}

private void updateOutputFormat() {
    if (config == null || !config.containsKey("ajpf.target_modelchecker")) {
        return;
    }

    String targetModelChecker = config.getProperty("ajpf.target_modelchecker");
    if ("spin".equals(targetModelChecker)) {
        output = OutputFormat.Promela;
    } else if ("prism".equals(targetModelChecker)) {
        output = OutputFormat.Prism;
    }
}

private String buildPrismModel() {
    StringBuilder model = new StringBuilder("dtmc\n\n module jpfModel\n");
    higheststatenum = states_by_num.size() - 1;

    model.append("state : [0 ..")
         .append(higheststatenum)
         .append("] init 0;\n");

    Map<Proposition, String> propertyNames = createPropertyNames();
    appendPrismInitialProperties(model, propertyNames);

    for (ModelState state : states_by_num.values()) {
        appendPrismTransitions(model, state, propertyNames);
    }

    return model.append("endmodule").toString();
}

private void appendPrismInitialProperties(
        StringBuilder model,
        Map<Proposition, String> propertyNames) {
    if (props.isEmpty()) {
        return;
    }

    ModelState initialState = states_by_num.get(0);
    for (Proposition proposition : props) {
        model.append(propertyNames.get(proposition))
             .append(": bool init ")
             .append(initialState.getProps().contains(proposition))
             .append(";\n");
    }
}

private void appendPrismTransitions(
        StringBuilder model,
        ModelState state,
        Map<Proposition, String> propertyNames) {
    int from = state.getNum();
    Set<Integer> edges = model_edges.get(from);
    if (edges == null) {
        return;
    }

    model.append("[] state = ")
         .append(from)
         .append(" -> ");

    boolean firstEdge = true;
    for (int to : edges) {
        if (!firstEdge) {
            model.append(" + ");
        }
        firstEdge = false;

        model.append(printEdge(from, to, output));
        appendPrismPropertyUpdates(model, states_by_num.get(to), propertyNames);
    }

    model.append(";\n");
}

private void appendPrismPropertyUpdates(
        StringBuilder model,
        ModelState destination,
        Map<Proposition, String> propertyNames) {
    for (Proposition proposition : props) {
        model.append(" & (")
             .append(propertyNames.get(proposition))
             .append("'= ")
             .append(destination.getProps().contains(proposition))
             .append(')');
    }
}

private String buildPromelaModel() {
    StringBuilder model = new StringBuilder();
    Map<Proposition, String> propertyNames = createPropertyNames();

    appendPromelaPropertyDeclarations(model, propertyNames);
    model.append("active proctype JPFModel()\n")
         .append("{\n");

    for (ModelState state : states_by_num.values()) {
        appendPromelaState(model, state, propertyNames);
    }

    return model.append('}').toString();
}

private Map<Proposition, String> createPropertyNames() {
    Map<Proposition, String> propertyNames = new HashMap<>();
    for (Proposition proposition : props) {
        propertyNames.put(
                proposition,
                convertPropForSpin(proposition.toString()));
    }
    return propertyNames;
}

private void appendPromelaPropertyDeclarations(
        StringBuilder model,
        Map<Proposition, String> propertyNames) {
    if (props.isEmpty()) {
        return;
    }

    model.append("bool ");
    boolean firstProperty = true;
    for (Proposition proposition : props) {
        if (!firstProperty) {
            model.append(", ");
        }
        firstProperty = false;
        model.append(propertyNames.get(proposition));
    }
    model.append("\n\n");
}

private void appendPromelaState(
        StringBuilder model,
        ModelState state,
        Map<Proposition, String> propertyNames) {
    int stateNumber = state.getNum();

    appendPromelaStateLabel(model, stateNumber);
    appendPromelaPropertyAssignments(model, state, propertyNames);

    Set<Integer> edges = model_edges.get(stateNumber);
    if (edges == null) {
        model.append("\tprintf(\"end state\\n\");\n");
    } else {
        appendPromelaTransitions(model, edges);
    }
}

private void appendPromelaStateLabel(StringBuilder model, int stateNumber) {
    model.append(promelaStateName(stateNumber)).append(":\n");
}

private void appendPromelaPropertyAssignments(
        StringBuilder model,
        ModelState state,
        Map<Proposition, String> propertyNames) {
    for (Proposition proposition : props) {
        model.append('\t')
             .append(propertyNames.get(proposition))
             .append(" = ")
             .append(state.getProps().contains(proposition))
             .append(";\n");
    }
}

private void appendPromelaTransitions(
        StringBuilder model,
        Set<Integer> edges) {
    if (edges.size() > 1) {
        model.append("\tif\n");
        for (int destination : edges) {
            model.append("\t:: goto ")
                 .append(promelaStateName(destination))
                 .append(";\n");
        }
        model.append("\tfi;\n");
        return;
    }

    for (int destination : edges) {
        model.append("\tgoto ")
             .append(promelaStateName(destination))
             .append(";\n");
    }
}

private String promelaStateName(int stateNumber) {
    return stateNumber < 0
            ? "end_state" + Math.abs(stateNumber)
            : "state" + stateNumber;
}

private String buildDefaultModel() {
    StringBuilder model = new StringBuilder()
            .append("MODEL PRODUCED BY AJPF\n")
            .append("Model States:\n")
            .append("=============\n\n");

    for (ModelState state : states_by_num.values()) {
        appendDefaultState(model, state);
    }

    model.append("\n")
         .append("Model Edges:\n")
         .append("=============\n\n");

    for (Map.Entry<Integer, Set<Integer>> entry : model_edges.entrySet()) {
        int from = entry.getKey();
        for (int to : entry.getValue()) {
            model.append(printEdge(from, to, output));
        }
    }

    return model.toString();
}

private void appendDefaultState(StringBuilder model, ModelState state) {
    model.append(state.toVerboseString()).append('\n');

    for (Proposition proposition : props) {
        model.append('\t')
             .append(proposition)
             .append(" = ")
             .append(state.getProps().contains(proposition))
             .append(";\n");
    }
}