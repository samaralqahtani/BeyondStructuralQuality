public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    try {
        String absFilename = MCAPLcontroller.getFilename(file);
        JSONObject model = (JSONObject) parser.parse(new FileReader(absFilename));

        parseMandatoryEntries(model);
        parseOptionalEntries(model);
        parseContextSpecificEntries(model);

    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void parseMandatoryEntries(JSONObject model) {
    JSONArray actions = (JSONArray) model.get("actions");
    JSONArraytoArrayListString(actions, this.actions);
}

private void parseOptionalEntries(JSONObject model) {
    parseJSONObject(model, "utilities", this::parseUtilities);
    parseJSONArray(model, "patients", this.patients);
    parseJSONArray(model, "consequences", this.consequences);
    parseJSONObject(model, "mechanisms", this::parseMechanisms);
    parseJSONArray(model, "goalbase", this.goalbase, () -> default_goals = this.goalbase);
    parseJSONObject(model, "affects", this::parseAffects, () -> default_affects = this.affects);
}

private void parseContextSpecificEntries(JSONObject model) {
    parseJSONObject(model, "context_background", this::parseContextBackground);
    parseJSONObject(model, "context_utilities", this::parseContextUtilities);
    parseJSONObject(model, "context_affects", this::parseContextAffects);
    parseJSONObject(model, "context_goals", this::parseContextGoals);
}

private void parseUtilities(JSONObject utilities) {
    JSONObjecttoHashDouble(utilities, this.utilities);
    default_utilities = this.utilities;
}

private void parseMechanisms(JSONObject mechanisms) {
    for (Object key : mechanisms.keySet()) {
        String value = (String) mechanisms.get(key);
        this.mechanisms.put((String) key, (Formula) new FormulaString("tmp").fromString(value));
    }
}

private void parseAffects(JSONObject affects) {
    for (Object key : affects.keySet()) {
        JSONArray list = (JSONArray) affects.get(key);
        ArrayList<Tuple<String, String>> tuples = parseTuples(list);
        this.affects.put((String) key, tuples);
    }
}

private void parseContextBackground(JSONObject contextBackground) {
    for (Object key : contextBackground.keySet()) {
        String value = (String) contextBackground.get(key);
        this.context_background.add(new Tuple<>(
                (Formula) new FormulaString("tmp").fromString((String) key),
                (FormulaString) new FormulaString("tmp").fromString(value)
        ));
    }
}

private void parseContextUtilities(JSONObject contextUtilities) {
    for (Object key : contextUtilities.keySet()) {
        VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble((JSONObject) contextUtilities.get(key), utilitiesForContext);
        this.context_utilities.put(
                (Formula) new FormulaString("tmp").fromString((String) key),
                utilitiesForContext
        );
    }
}

private void parseContextAffects(JSONObject contextAffects) {
    for (Object key : contextAffects.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
        JSONObject affects = (JSONObject) contextAffects.get(key);
        for (Object subKey : affects.keySet()) {
            JSONArray list = (JSONArray) affects.get(subKey);
            ArrayList<Tuple<String, String>> tuples = parseTuples(list);
            affectsForContext.put((String) subKey, tuples);
        }
        this.context_affects.put(
                (Formula) new FormulaString("tmp").fromString((String) key),
                affectsForContext
        );
    }
}

private void parseContextGoals(JSONObject contextGoals) {
    for (Object key : contextGoals.keySet()) {
        JSONArray values = (JSONArray) contextGoals.get(key);
        ArrayList<String> goals = new ArrayList<>();
        JSONArraytoArrayListString(values, goals);
        this.context_goals.put(
                (Formula) new FormulaString("tmp").fromString((String) key),
                goals
        );
    }
}

private ArrayList<Tuple<String, String>> parseTuples(JSONArray list) {
    ArrayList<Tuple<String, String>> tuples = new ArrayList<>();
    for (Object item : list) {
        JSONArray tuple = (JSONArray) item;
        tuples.add(new Tuple<>((String) tuple.get(0), (String) tuple.get(1)));
    }
    return tuples;
}

private void parseJSONArray(JSONObject model, String key, ArrayList<String> targetList) {
    parseJSONArray(model, key, targetList, null);
}

private void parseJSONArray(JSONObject model, String key, ArrayList<String> targetList, Runnable postProcessing) {
    try {
        JSONArray array = (JSONArray) model.get(key);
        if (array != null) {
            JSONArraytoArrayListString(array, targetList);
            if (postProcessing != null) postProcessing.run();
        }
    } catch (Exception ignored) {
    }
}

private void parseJSONObject(JSONObject model, String key, Consumer<JSONObject> parser) {
    parseJSONObject(model, key, parser, null);
}

private void parseJSONObject(JSONObject model, String key, Consumer<JSONObject> parser, Runnable postProcessing) {
    try {
        JSONObject object = (JSONObject) model.get(key);
        if (object != null) {
            parser.accept(object);
            if (postProcessing != null) postProcessing.run();
        }
    } catch (Exception ignored) {
    }
}