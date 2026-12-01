public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    try {
        String absFilename = MCAPLcontroller.getFilename(file);
        JSONObject model = (JSONObject) parser.parse(new FileReader(absFilename));

        parseJSONArrayToList(model, "actions", this.actions);
        parseOptionalJSONObject(model, "utilities", this::parseUtilities);
        parseJSONArrayToList(model, "patients", this.patients);
        parseJSONArrayToList(model, "consequences", this.consequences);
        parseOptionalJSONObject(model, "mechanisms", this::parseMechanisms);
        parseJSONArrayToList(model, "goalbase", this.goalbase);
        default_goals = this.goalbase;
        parseOptionalJSONObject(model, "affects", this::parseAffects);
        parseOptionalJSONObject(model, "context_background", this::parseContextBackground);
        parseOptionalJSONObject(model, "context_utilities", this::parseContextUtilities);
        parseOptionalJSONObject(model, "context_affects", this::parseContextAffects);
        parseOptionalJSONObject(model, "context_goals", this::parseContextGoals);

    } catch (Exception e) {
        System.err.println("Error parsing file: " + e.getMessage());
    }
}

private void parseJSONArrayToList(JSONObject model, String key, ArrayList<String> targetList) {
    JSONArray jsonArray = (JSONArray) model.get(key);
    if (jsonArray != null) {
        JSONArraytoArrayListString(jsonArray, targetList);
    }
}

private void parseOptionalJSONObject(JSONObject model, String key, JSONObjectParser parser) {
    JSONObject jsonObject = (JSONObject) model.get(key);
    if (jsonObject != null) {
        parser.parse(jsonObject);
    }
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

@FunctionalInterface
private interface JSONObjectParser {
    void parse(JSONObject jsonObject);
}