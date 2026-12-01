public void parseFromFile(String file) {
    try {
        String filename = MCAPLcontroller.getFilename(file);
        JSONObject model;

        try (FileReader reader = new FileReader(filename)) {
            model = (JSONObject) new JSONParser().parse(reader);
        }

        JSONArraytoArrayListString((JSONArray) model.get("actions"), actions);

        parseOptional(() -> loadUtilities(model.get("utilities")));
        parseOptional(() -> loadPatients(model.get("patients")));
        parseOptional(() -> loadConsequences(model.get("consequences")));
        parseOptional(() -> loadMechanisms(model.get("mechanisms")));
        parseOptional(() -> loadGoals(model.get("goalbase")));
        parseOptional(() -> loadAffects(model.get("affects")));
        parseOptional(() -> loadContextBackground(model.get("context_background")));
        parseOptional(() -> loadContextUtilities(model.get("context_utilities")));
        parseOptional(() -> loadContextAffects(model.get("context_affects")));
        parseOptional(() -> loadContextGoals(model.get("context_goals")));
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void parseOptional(Runnable loader) {
    try {
        loader.run();
    } catch (Exception ignored) {
        // Optional sections may be absent or malformed.
    }
}

private void loadUtilities(Object value) {
    JSONObjecttoHashDouble((JSONObject) value, utilities);
    default_utilities = utilities;
}

private void loadPatients(Object value) {
    if (value != null) {
        JSONArraytoArrayListString((JSONArray) value, patients);
    }
}

private void loadConsequences(Object value) {
    JSONArraytoArrayListString((JSONArray) value, consequences);
}

private void loadMechanisms(Object value) {
    ((JSONObject) value).forEach((key, formula) ->
            mechanisms.put((String) key, parseFormula(formula)));
}

private void loadGoals(Object value) {
    JSONArraytoArrayListString((JSONArray) value, goalbase);
    default_goals = goalbase;
}

private void loadAffects(Object value) {
    if (value != null) {
        populateAffects((JSONObject) value, affects);
    }
    default_affects = affects;
}

private void loadContextBackground(Object value) {
    ((JSONObject) value).forEach((context, backgroundFormula) ->
            context_background.add(new Tuple<>(
                    parseFormula(context),
                    parseFormulaString(backgroundFormula))));
}

private void loadContextUtilities(Object value) {
    ((JSONObject) value).forEach((context, contextValues) -> {
        VerifyMap<String, Double> values = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble((JSONObject) contextValues, values);
        context_utilities.put(parseFormula(context), values);
    });
}

private void loadContextAffects(Object value) {
    ((JSONObject) value).forEach((context, contextValues) -> {
        VerifyMap<String, ArrayList<Tuple<String, String>>> values =
                new VerifyMap<>();
        populateAffects((JSONObject) contextValues, values);
        context_affects.put(parseFormula(context), values);
    });
}

private void loadContextGoals(Object value) {
    ((JSONObject) value).forEach((context, contextValues) -> {
        ArrayList<String> values = new ArrayList<>();
        JSONArraytoArrayListString((JSONArray) contextValues, values);
        context_goals.put(parseFormula(context), values);
    });
}

private void populateAffects(
        JSONObject source,
        Map<String, ArrayList<Tuple<String, String>>> destination) {

    source.forEach((key, value) ->
            destination.put((String) key, parseAffects((JSONArray) value)));
}

private ArrayList<Tuple<String, String>> parseAffects(JSONArray values) {
    ArrayList<Tuple<String, String>> result = new ArrayList<>();

    values.forEach(value -> {
        JSONArray tuple = (JSONArray) value;
        result.add(new Tuple<>(
                (String) tuple.get(0),
                (String) tuple.get(1)));
    });

    return result;
}

private Formula parseFormula(Object value) {
    return (Formula) new FormulaString("tmp").fromString((String) value);
}

private FormulaString parseFormulaString(Object value) {
    return (FormulaString) new FormulaString("tmp").fromString((String) value);
}