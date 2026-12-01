public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    try {
        String absFilename = MCAPLcontroller.getFilename(file);
        JSONObject model = (JSONObject) parser.parse(new FileReader(absFilename));

        parseJSONArrayToList(model, "actions", this.actions);
        parseJSONObjectToHashMap(model, "utilities", this.utilities, () -> default_utilities = new HashMap<>(this.utilities));
        parseJSONArrayToList(model, "patients", this.patients);
        parseJSONArrayToList(model, "consequences", this.consequences);
        parseMechanisms(model);
        parseJSONArrayToList(model, "goalbase", this.goalbase, () -> default_goals = new ArrayList<>(this.goalbase));
        parseAffects(model);
        parseContextData(model, "context_background", this.context_background, this::parseContextBackground);
        parseContextData(model, "context_utilities", this.context_utilities, this::parseContextUtilities);
        parseContextData(model, "context_affects", this.context_affects, this::parseContextAffects);
        parseContextData(model, "context_goals", this.context_goals, this::parseContextGoals);

    } catch (Exception e) {
        System.err.println("Error parsing file: " + e.getMessage());
    }
}

private void parseJSONArrayToList(JSONObject model, String key, ArrayList<String> targetList) {
    parseJSONArrayToList(model, key, targetList, null);
}

private void parseJSONArrayToList(JSONObject model, String key, ArrayList<String> targetList, Runnable postProcessing) {
    try {
        JSONArray array = (JSONArray) model.get(key);
        if (array != null) {
            JSONArraytoArrayListString(array, targetList);
            if (postProcessing != null) postProcessing.run();
        }
    } catch (Exception ignored) {
    }
}

private void parseJSONObjectToHashMap(JSONObject model, String key, HashMap<String, Double> targetMap, Runnable postProcessing) {
    try {
        JSONObject jsonObject = (JSONObject) model.get(key);
        if (jsonObject != null) {
            JSONObjecttoHashDouble(jsonObject, targetMap);
            if (postProcessing != null) postProcessing.run();
        }
    } catch (Exception ignored) {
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
    } catch (Exception ignored) {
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
            default_affects = new HashMap<>(this.affects);
        }
    } catch (Exception ignored) {
    }
}

private <T> void parseContextData(JSONObject model, String key, T target, ContextParser<T> parser) {
    try {
        JSONObject contextData = (JSONObject) model.get(key);
        if (contextData != null) {
            parser.parse(contextData, target);
        }
    } catch (Exception ignored) {
    }
}

private void parseContextBackground(JSONObject contextData, ArrayList<Tuple<Formula, FormulaString>> target) {
    for (Object key : contextData.keySet()) {
        String value = (String) contextData.get(key);
        target.add(new Tuple<>(
                new FormulaString("tmp").fromString((String) key),
                new FormulaString("tmp").fromString(value)
        ));
    }
}

private void parseContextUtilities(JSONObject contextData, VerifyMap<Formula, VerifyMap<String, Double>> target) {
    for (Object key : contextData.keySet()) {
        VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble((JSONObject) contextData.get(key), utilitiesForContext);
        target.put(new FormulaString("tmp").fromString((String) key), utilitiesForContext);
    }
}

private void parseContextAffects(JSONObject contextData, VerifyMap<Formula, VerifyMap<String, ArrayList<Tuple<String, String>>>> target) {
    for (Object key : contextData.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
        JSONObject affects = (JSONObject) contextData.get(key);
        for (Object subKey : affects.keySet()) {
            JSONArray list = (JSONArray) affects.get(subKey);
            ArrayList<Tuple<String, String>> tuples = new ArrayList<>();
            for (Object item : list) {
                JSONArray tuple = (JSONArray) item;
                tuples.add(new Tuple<>((String) tuple.get(0), (String) tuple.get(1)));
            }
            affectsForContext.put((String) subKey, tuples);
        }
        target.put(new FormulaString("tmp").fromString((String) key), affectsForContext);
    }
}

private void parseContextGoals(JSONObject contextData, HashMap<Formula, ArrayList<String>> target) {
    for (Object key : contextData.keySet()) {
        JSONArray goals = (JSONArray) contextData.get(key);
        ArrayList<String> goalList = new ArrayList<>();
        JSONArraytoArrayListString(goals, goalList);
        target.put(new FormulaString("tmp").fromString((String) key), goalList);
    }
}

@FunctionalInterface
private interface ContextParser<T> {
    void parse(JSONObject contextData, T target);
}