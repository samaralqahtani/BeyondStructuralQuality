public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    String absoluteFilename = MCAPLcontroller.getFilename(file);

    try (FileReader reader = new FileReader(absoluteFilename)) {
        JSONObject model = (JSONObject) parser.parse(reader);

        parseRequiredActions(model);
        parseOptional(() -> parseUtilities(model));
        parseOptional(() -> parsePatients(model));
        parseOptional(() -> parseConsequences(model));
        parseOptional(() -> parseMechanisms(model));
        parseOptional(() -> parseGoalbase(model));
        parseOptional(() -> parseAffects(model));
        parseOptional(() -> parseContextBackground(model));
        parseOptional(() -> parseContextUtilities(model));
        parseOptional(() -> parseContextAffects(model));
        parseOptional(() -> parseContextGoals(model));
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void parseRequiredActions(JSONObject model) {
    JSONArraytoArrayListString((JSONArray) model.get("actions"), actions);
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
        consequences
    );
}

private void parseMechanisms(JSONObject model) {
    JSONObject values = (JSONObject) model.get("mechanisms");

    for (Object key : values.keySet()) {
        mechanisms.put(
            (String) key,
            parseFormula((String) values.get(key))
        );
    }
}

private void parseGoalbase(JSONObject model) {
    JSONArraytoArrayListString((JSONArray) model.get("goalbase"), goalbase);
    default_goals = goalbase;
}

private void parseAffects(JSONObject model) {
    JSONObject values = (JSONObject) model.get("affects");

    if (values != null) {
        for (Object key : values.keySet()) {
            affects.put(
                (String) key,
                parseAffectTuples((JSONArray) values.get(key))
            );
        }
    }

    default_affects = affects;
}

private void parseContextBackground(JSONObject model) {
    JSONObject values = (JSONObject) model.get("context_background");
    if (values == null) {
        return;
    }

    for (Object key : values.keySet()) {
        context_background.add(
            new Tuple<Formula, FormulaString>(
                parseFormula((String) key),
                parseFormulaString((String) values.get(key))
            )
        );
    }
}

private void parseContextUtilities(JSONObject model) {
    JSONObject values = (JSONObject) model.get("context_utilities");
    if (values == null) {
        return;
    }

    for (Object key : values.keySet()) {
        VerifyMap<String, Double> contextualUtilities =
            new VerifyMap<String, Double>();

        JSONObjecttoVerifyHashDouble(
            (JSONObject) values.get(key),
            contextualUtilities
        );

        context_utilities.put(
            parseFormula((String) key),
            contextualUtilities
        );
    }
}

private void parseContextAffects(JSONObject model) {
    JSONObject values = (JSONObject) model.get("context_affects");
    if (values == null) {
        return;
    }

    for (Object contextKey : values.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> contextualAffects =
            new VerifyMap<String, ArrayList<Tuple<String, String>>>();

        JSONObject affectGroups = (JSONObject) values.get(contextKey);
        for (Object affectKey : affectGroups.keySet()) {
            contextualAffects.put(
                (String) affectKey,
                parseAffectTuples((JSONArray) affectGroups.get(affectKey))
            );
        }

        context_affects.put(
            parseFormula((String) contextKey),
            contextualAffects
        );
    }
}

private void parseContextGoals(JSONObject model) {
    JSONObject values = (JSONObject) model.get("context_goals");
    if (values == null) {
        return;
    }

    for (Object key : values.keySet()) {
        ArrayList<String> goals = new ArrayList<String>();
        JSONArraytoArrayListString((JSONArray) values.get(key), goals);
        context_goals.put(parseFormula((String) key), goals);
    }
}

private ArrayList<Tuple<String, String>> parseAffectTuples(JSONArray values) {
    ArrayList<Tuple<String, String>> result =
        new ArrayList<Tuple<String, String>>();

    for (Object value : values) {
        JSONArray tuple = (JSONArray) value;
        result.add(
            new Tuple<String, String>(
                (String) tuple.get(0),
                (String) tuple.get(1)
            )
        );
    }

    return result;
}

private Formula parseFormula(String value) {
    return (Formula) new FormulaString("tmp").fromString(value);
}

private FormulaString parseFormulaString(String value) {
    return (FormulaString) new FormulaString("tmp").fromString(value);
}

private void parseOptional(OptionalSection section) {
    try {
        section.parse();
    } catch (Exception ignored) {
        // Optional or malformed sections do not prevent the model from loading.
    }
}

@FunctionalInterface
private interface OptionalSection {
    void parse() throws Exception;
}