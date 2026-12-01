public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    String absoluteFilename = MCAPLcontroller.getFilename(file);

    try (FileReader reader = new FileReader(absoluteFilename)) {
        JSONObject model = (JSONObject) parser.parse(reader);

        JSONArraytoArrayListString((JSONArray) model.get("actions"), actions);

        loadOptional(model, "utilities", this::loadUtilities);
        loadOptional(model, "patients", value ->
                JSONArraytoArrayListString((JSONArray) value, patients));
        loadOptional(model, "consequences", value ->
                JSONArraytoArrayListString((JSONArray) value, consequences));
        loadOptional(model, "mechanisms", this::loadMechanisms);
        loadOptional(model, "goalbase", this::loadGoalbase);
        loadOptional(model, "affects", this::loadAffects);
        loadOptional(model, "context_background", this::loadContextBackground);
        loadOptional(model, "context_utilities", this::loadContextUtilities);
        loadOptional(model, "context_affects", this::loadContextAffects);
        loadOptional(model, "context_goals", this::loadContextGoals);
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void loadOptional(
        JSONObject model,
        String property,
        OptionalModelLoader loader) {
    try {
        loader.load(model.get(property));
    } catch (Exception ignored) {
        // Optional or malformed entries do not prevent the rest of the model loading.
    }
}

private void loadUtilities(Object value) {
    JSONObjecttoHashDouble((JSONObject) value, utilities);
    default_utilities = utilities;
}

private void loadMechanisms(Object value) {
    JSONObject mechanismValues = (JSONObject) value;
    if (mechanismValues == null) {
        return;
    }

    for (Object key : mechanismValues.keySet()) {
        mechanisms.put(
                (String) key,
                parseFormula((String) mechanismValues.get(key)));
    }
}

private void loadGoalbase(Object value) {
    JSONArraytoArrayListString((JSONArray) value, goalbase);
    default_goals = goalbase;
}

private void loadAffects(Object value) {
    JSONObject affectValues = (JSONObject) value;
    if (affectValues != null) {
        populateAffects(affectValues, affects);
    }
    default_affects = affects;
}

private void loadContextBackground(Object value) {
    JSONObject backgroundValues = (JSONObject) value;
    if (backgroundValues == null) {
        return;
    }

    for (Object key : backgroundValues.keySet()) {
        context_background.add(new Tuple<>(
                parseFormula((String) key),
                parseFormulaString((String) backgroundValues.get(key))));
    }
}

private void loadContextUtilities(Object value) {
    JSONObject utilityContexts = (JSONObject) value;
    if (utilityContexts == null) {
        return;
    }

    for (Object key : utilityContexts.keySet()) {
        VerifyMap<String, Double> contextValues = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble(
                (JSONObject) utilityContexts.get(key),
                contextValues);
        context_utilities.put(parseFormula((String) key), contextValues);
    }
}

private void loadContextAffects(Object value) {
    JSONObject affectContexts = (JSONObject) value;
    if (affectContexts == null) {
        return;
    }

    for (Object key : affectContexts.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> contextValues =
                new VerifyMap<>();
        populateAffects((JSONObject) affectContexts.get(key), contextValues);
        context_affects.put(parseFormula((String) key), contextValues);
    }
}

private void loadContextGoals(Object value) {
    JSONObject goalContexts = (JSONObject) value;
    if (goalContexts == null) {
        return;
    }

    for (Object key : goalContexts.keySet()) {
        ArrayList<String> goals = new ArrayList<>();
        JSONArraytoArrayListString((JSONArray) goalContexts.get(key), goals);
        context_goals.put(parseFormula((String) key), goals);
    }
}

private void populateAffects(
        JSONObject affectValues,
        Map<String, ArrayList<Tuple<String, String>>> destination) {
    for (Object key : affectValues.keySet()) {
        destination.put(
                (String) key,
                parseAffectTuples((JSONArray) affectValues.get(key)));
    }
}

private ArrayList<Tuple<String, String>> parseAffectTuples(JSONArray values) {
    ArrayList<Tuple<String, String>> tuples = new ArrayList<>();

    for (Object value : values) {
        JSONArray tuple = (JSONArray) value;
        tuples.add(new Tuple<>(
                (String) tuple.get(0),
                (String) tuple.get(1)));
    }

    return tuples;
}

private Formula parseFormula(String value) {
    return (Formula) new FormulaString("tmp").fromString(value);
}

private FormulaString parseFormulaString(String value) {
    return (FormulaString) new FormulaString("tmp").fromString(value);
}

@FunctionalInterface
private interface OptionalModelLoader {
    void load(Object value) throws Exception;
}