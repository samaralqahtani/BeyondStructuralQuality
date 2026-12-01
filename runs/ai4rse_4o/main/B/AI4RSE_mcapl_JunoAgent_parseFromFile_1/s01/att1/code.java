public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    try {
        String absFilename = MCAPLcontroller.getFilename(file);
        JSONObject model = (JSONObject) parser.parse(new FileReader(absFilename));

        parseJSONArrayToList(model, "actions", this.actions);
        parseOptionalUtilities(model);
        parseJSONArrayToList(model, "patients", this.patients);
        parseJSONArrayToList(model, "consequences", this.consequences);
        parseMechanisms(model);
        parseJSONArrayToList(model, "goalbase", this.goalbase);
        default_goals = this.goalbase;
        parseAffects(model);
        parseContextSpecificData(model, "context_background", this::parseContextBackground);
        parseContextSpecificData(model, "context_utilities", this::parseContextUtilities);
        parseContextSpecificData(model, "context_affects", this::parseContextAffects);
        parseContextSpecificData(model, "context_goals", this::parseContextGoals);

    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void parseJSONArrayToList(JSONObject model, String key, ArrayList<String> targetList) {
    try {
        JSONArray jsonArray = (JSONArray) model.get(key);
        if (jsonArray != null) {
            JSONArraytoArrayListString(jsonArray, targetList);
        }
    } catch (Exception e) {
        // Log or handle exception if necessary
    }
}

private void parseOptionalUtilities(JSONObject model) {
    try {
        JSONObject utilities = (JSONObject) model.get("utilities");
        if (utilities != null) {
            JSONObjecttoHashDouble(utilities, this.utilities);
            default_utilities = this.utilities;
        }
    } catch (Exception e) {
        // Log or handle exception if necessary
    }
}

private void parseMechanisms(JSONObject model) {
    try {
        JSONObject mechanisms = (JSONObject) model.get("mechanisms");
        if (mechanisms != null) {
            for (Object key : mechanisms.keySet()) {
                String value = (String) mechanisms.get(key);
                this.mechanisms.put((String) key, new FormulaString("tmp").fromString(value));
            }
        }
    } catch (Exception e) {
        // Log or handle exception if necessary
    }
}

private void parseAffects(JSONObject model) {
    try {
        JSONObject affects = (JSONObject) model.get("affects");
        if (affects != null) {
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
    } catch (Exception e) {
        // Log or handle exception if necessary
    }
}

private void parseContextSpecificData(JSONObject model, String key, ContextParser parser) {
    try {
        JSONObject contextData = (JSONObject) model.get(key);
        if (contextData != null) {
            parser.parse(contextData);
        }
    } catch (Exception e) {
        // Log or handle exception if necessary
    }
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
private interface ContextParser {
    void parse(JSONObject contextData);
}