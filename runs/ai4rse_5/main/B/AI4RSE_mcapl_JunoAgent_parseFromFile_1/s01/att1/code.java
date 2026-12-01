public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    String filename = MCAPLcontroller.getFilename(file);

    try (FileReader reader = new FileReader(filename)) {
        JSONObject model = (JSONObject) parser.parse(reader);

        JSONArraytoArrayListString((JSONArray) model.get("actions"), actions);

        parseOptional(() -> parseUtilities(model));
        parseOptional(() -> parseStringArray(model, "patients", patients));
        parseOptional(() -> parseStringArray(model, "consequences", consequences));
        parseOptional(() -> parseMechanisms(model));
        parseOptional(() -> parseGoalbase(model));
        parseOptional(() -> parseDefaultAffects(model));
        parseOptional(() -> parseContextBackground(model));
        parseOptional(() -> parseContextUtilities(model));
        parseOptional(() -> parseContextAffects(model));
        parseOptional(() -> parseContextGoals(model));
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void parseUtilities(JSONObject model) {
    JSONObject values = (JSONObject) model.get("utilities");
    JSONObjecttoHashDouble(values, utilities);
    default_utilities = utilities;
}

private void parseStringArray(
        JSONObject model,
        String property,
        ArrayList<String> destination) {

    JSONArray values = (JSONArray) model.get(property);
    if (values != null) {
        JSONArraytoArrayListString(values, destination);
    }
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

private void parseGoalbase(JSONObject model) {
    JSONArray values = (JSONArray) model.get("goalbase");
    JSONArraytoArrayListString(values, goalbase);
    default_goals = goalbase;
}

private void parseDefaultAffects(JSONObject model) {
    parseAffects(
            (JSONObject) model.get("affects"),
            affects);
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
        VerifyMap<String, Double> valuesForContext = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble(
                (JSONObject) values.get(key),
                valuesForContext);
        context_utilities.put(
                parseFormula((String) key),
                valuesForContext);
    }
}

private void parseContextAffects(JSONObject model) {
    JSONObject values = (JSONObject) model.get("context_affects");
    if (values == null) {
        return;
    }

    for (Object key : values.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> valuesForContext =
                new VerifyMap<>();
        parseAffects(
                (JSONObject) values.get(key),
                valuesForContext);
        context_affects.put(
                parseFormula((String) key),
                valuesForContext);
    }
}

private void parseContextGoals(JSONObject model) {
    JSONObject values = (JSONObject) model.get("context_goals");
    if (values == null) {
        return;
    }

    for (Object key : values.keySet()) {
        ArrayList<String> goalsForContext = new ArrayList<>();
        JSONArraytoArrayListString(
                (JSONArray) values.get(key),
                goalsForContext);
        context_goals.put(
                parseFormula((String) key),
                goalsForContext);
    }
}

private void parseAffects(
        JSONObject values,
        Map<String, ArrayList<Tuple<String, String>>> destination) {

    if (values == null) {
        return;
    }

    for (Object key : values.keySet()) {
        destination.put(
                (String) key,
                parseAffectList((JSONArray) values.get(key)));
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

private void parseOptional(OptionalSectionParser parser) {
    try {
        parser.parse();
    } catch (Exception ignored) {
        // Optional malformed or missing sections do not invalidate the model.
    }
}

@FunctionalInterface
private interface OptionalSectionParser {
    void parse() throws Exception;
}