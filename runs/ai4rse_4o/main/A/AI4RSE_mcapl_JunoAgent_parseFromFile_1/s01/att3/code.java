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
    parseJSONArray(model, "actions", this.actions);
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
    mechanisms.forEach((key, value) -> {
        this.mechanisms.put((String) key, new FormulaString("tmp").fromString((String) value));
    });
}

private void parseAffects(JSONObject affects) {
    affects.forEach((key, value) -> {
        JSONArray list = (JSONArray) value;
        ArrayList<Tuple<String, String>> tuples = parseTuples(list);
        this.affects.put((String) key, tuples);
    });
    default_affects = this.affects;
}

private void parseContextBackground(JSONObject contextBackground) {
    contextBackground.forEach((key, value) -> {
        this.context_background.add(new Tuple<>(
                new FormulaString("tmp").fromString((String) key),
                new FormulaString("tmp").fromString((String) value)
        ));
    });
}

private void parseContextUtilities(JSONObject contextUtilities) {
    contextUtilities.forEach((key, value) -> {
        VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble((JSONObject) value, utilitiesForContext);
        this.context_utilities.put(new FormulaString("tmp").fromString((String) key), utilitiesForContext);
    });
}

private void parseContextAffects(JSONObject contextAffects) {
    contextAffects.forEach((key, value) -> {
        VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
        JSONObject affects = (JSONObject) value;
        affects.forEach((subKey, subValue) -> {
            JSONArray list = (JSONArray) subValue;
            ArrayList<Tuple<String, String>> tuples = parseTuples(list);
            affectsForContext.put((String) subKey, tuples);
        });
        this.context_affects.put(new FormulaString("tmp").fromString((String) key), affectsForContext);
    });
}

private void parseContextGoals(JSONObject contextGoals) {
    contextGoals.forEach((key, value) -> {
        JSONArray goalsArray = (JSONArray) value;
        ArrayList<String> goals = new ArrayList<>();
        JSONArraytoArrayListString(goalsArray, goals);
        this.context_goals.put(new FormulaString("tmp").fromString((String) key), goals);
    });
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

private ArrayList<Tuple<String, String>> parseTuples(JSONArray list) {
    ArrayList<Tuple<String, String>> tuples = new ArrayList<>();
    for (Object item : list) {
        JSONArray tuple = (JSONArray) item;
        tuples.add(new Tuple<>((String) tuple.get(0), (String) tuple.get(1)));
    }
    return tuples;
}