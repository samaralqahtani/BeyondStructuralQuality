public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    String filename = MCAPLcontroller.getFilename(file);

    try (FileReader reader = new FileReader(filename)) {
        JSONObject model = (JSONObject) parser.parse(reader);

        JSONArraytoArrayListString((JSONArray) model.get("actions"), actions);

        parseOptional(() -> parseUtilities(model));
        parseOptional(() -> parsePatients(model));
        parseOptional(() -> parseConsequences(model));
        parseOptional(() -> parseMechanisms(model));
        parseOptional(() -> parseGoals(model));
        parseOptional(() -> parseAffects(model));
        parseOptional(() -> parseContextBackground(model));
        parseOptional(() -> parseContextUtilities(model));
        parseOptional(() -> parseContextAffects(model));
        parseOptional(() -> parseContextGoals(model));
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void parseUtilities(JSONObject model) {
    JSONObjecttoHashDouble((JSONObject) model.get("utilities"), utilities);
    default_utilities = utilities;
}

private void parsePatients(JSONObject model) {
    JSONArray values = (JSONArray) model.get("patients");
    if (values != null) {
        JSONArraytoArrayListString(values, patients);
    }
}

private void parseConsequences(JSONObject model) {
    JSONArraytoArrayListString(
            (JSONArray) model.get("consequences"),
            consequences);
}

private void parseMechanisms(JSONObject model) {
    JSONObject values = (JSONObject) model.get("mechanisms");
    if (values == null) {
        return;
    }

    for (Object key : values.keySet()) {
        mechanisms.put(
                (String) key,
                parseFormula((String) values.get(key)));
    }
}

private void parseGoals(JSONObject model) {
    JSONArraytoArrayListString(
            (JSONArray) model.get("goalbase"),
            goalbase);
    default_goals = goalbase;
}

private void parseAffects(JSONObject model) {
    JSONObject values = (JSONObject) model.get("affects");
    if (values != null) {
        populateAffects(values, affects);
    }
    default_affects = affects;
}

private void parseContextBackground(JSONObject model) {
    JSONObject values = (JSONObject) model.get("context_background");
    if (values == null) {
        return;
    }

    for (Object key : values.keySet()) {
        context_background.add(new Tuple<>(
                parseFormula((String) key),
                parseFormulaString((String) values.get(key))));
    }
}

private void parseContextUtilities(JSONObject model) {
    JSONObject values = (JSONObject) model.get("context_utilities");
    if (values == null) {
        return;
    }

    for (Object key : values.keySet()) {
        VerifyMap<String, Double> contextValues = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble(
                (JSONObject) values.get(key),
                contextValues);
        context_utilities.put(parseFormula((String) key), contextValues);
    }
}

private void parseContextAffects(JSONObject model) {
    JSONObject values = (JSONObject) model.get("context_affects");
    if (values == null) {
        return;
    }

    for (Object key : values.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> contextValues =
                new VerifyMap<>();
        populateAffects((JSONObject) values.get(key), contextValues);
        context_affects.put(parseFormula((String) key), contextValues);
    }
}

private void parseContextGoals(JSONObject model) {
    JSONObject values = (JSONObject) model.get("context_goals");
    if (values == null) {
        return;
    }

    for (Object key : values.keySet()) {
        ArrayList<String> goals = new ArrayList<>();
        JSONArraytoArrayListString((JSONArray) values.get(key), goals);
        context_goals.put(parseFormula((String) key), goals);
    }
}

private void populateAffects(
        JSONObject source,
        Map<String, ArrayList<Tuple<String, String>>> destination) {
    for (Object key : source.keySet()) {
        destination.put(
                (String) key,
                parseAffectList((JSONArray) source.get(key)));
    }
}

private ArrayList<Tuple<String, String>> parseAffectList(JSONArray values) {
    ArrayList<Tuple<String, String>> result = new ArrayList<>();

    for (Object value : values) {
        JSONArray tuple = (JSONArray) value;
        result.add(new Tuple<>(
                (String) tuple.get(0),
                (String) tuple.get(1)));
    }

    return result;
}

private Formula parseFormula(String value) {
    return (Formula) new FormulaString("tmp").fromString(value);
}

private FormulaString parseFormulaString(String value) {
    return (FormulaString) new FormulaString("tmp").fromString(value);
}

private void parseOptional(OptionalJsonParser parser) {
    try {
        parser.parse();
    } catch (Exception ignored) {
        // Optional malformed or missing sections retain their existing values.
    }
}

@FunctionalInterface
private interface OptionalJsonParser {
    void parse() throws Exception;
}