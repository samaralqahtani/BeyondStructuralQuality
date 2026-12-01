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
    parseJSONArray(model, "goalbase", this.goalbase);
    parseJSONObject(model, "affects", this::parseAffects);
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
        this.mechanisms.put((String) key, new FormulaString("tmp").fromString(value));
    }
}

private void parseAffects(JSONObject affects) {
    for (Object key : affects.keySet()) {
        JSONArray list = (JSONArray) affects.get(key);
        ArrayList<Tuple<String, String>> tuples = new ArrayList<>();
        for (Object item : list) {
            JSONArray tuple = (JSONArray) item;
            tuples.add(new Tuple<>((String) tuple.get(0), (String) tuple.get(1)));
        }
        this.affects.put((String) key, tuples);
    }
    default_affects = this.affects;
}

private void parseContextBackground(JSONObject contextBackground) {
    for (Object key : contextBackground.keySet()) {
        String value = (String) contextBackground.get(key);
        this.context_background.add(new Tuple<>(
                new FormulaString("tmp").fromString((String) key),
                new FormulaString("tmp").fromString(value)
        ));
    }
}

private void parseContextUtilities(JSONObject contextUtilities) {
    for (Object key : contextUtilities.keySet()) {
        VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble((JSONObject) contextUtilities.get(key), utilitiesForContext);
        this.context_utilities.put(new FormulaString("tmp").fromString((String) key), utilitiesForContext);
    }
}

private void parseContextAffects(JSONObject contextAffects) {
    for (Object key : contextAffects.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
        JSONObject affects = (JSONObject) contextAffects.get(key);
        for (Object subKey : affects.keySet()) {
            JSONArray list = (JSONArray) affects.get(subKey);
            ArrayList<Tuple<String, String>> tuples = new ArrayList<>();
            for (Object item : list) {
                JSONArray tuple = (JSONArray) item;
                tuples.add(new Tuple<>((String) tuple.get(0), (String) tuple.get(1)));
            }
            affectsForContext.put((String) subKey, tuples);
        }
        this.context_affects.put(new FormulaString("tmp").fromString((String) key), affectsForContext);
    }
}

private void parseContextGoals(JSONObject contextGoals) {
    for (Object key : contextGoals.keySet()) {
        JSONArray goalsArray = (JSONArray) contextGoals.get(key);
        ArrayList<String> goals = new ArrayList<>();
        JSONArraytoArrayListString(goalsArray, goals);
        this.context_goals.put(new FormulaString("tmp").fromString((String) key), goals);
    }
}

private void parseJSONArray(JSONObject model, String key, ArrayList<String> targetList) {
    try {
        JSONArray array = (JSONArray) model.get(key);
        if (array != null) {
            JSONArraytoArrayListString(array, targetList);
        }
    } catch (Exception ignored) {
    }
}

private void parseJSONObject(JSONObject model, String key, Consumer<JSONObject> parser) {
    try {
        JSONObject object = (JSONObject) model.get(key);
        if (object != null) {
            parser.accept(object);
        }
    } catch (Exception ignored) {
    }
}