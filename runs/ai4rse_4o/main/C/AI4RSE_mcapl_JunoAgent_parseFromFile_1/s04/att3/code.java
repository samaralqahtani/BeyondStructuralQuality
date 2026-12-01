public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    try {
        String absFilename = MCAPLcontroller.getFilename(file);
        JSONObject model = (JSONObject) parser.parse(new FileReader(absFilename));

        parseJSONArrayToList(model, "actions", this.actions);
        parseOptionalJSONObjectToHashMap(model, "utilities", this.utilities, () -> this.default_utilities = new HashMap<>(this.utilities));
        parseJSONArrayToList(model, "patients", this.patients);
        parseJSONArrayToList(model, "consequences", this.consequences);
        parseMechanisms(model);
        parseJSONArrayToList(model, "goalbase", this.goalbase, () -> this.default_goals = new ArrayList<>(this.goalbase));
        parseAffects(model);
        parseContextData(model, "context_background", this::parseContextBackground);
        parseContextData(model, "context_utilities", this::parseContextUtilities);
        parseContextData(model, "context_affects", this::parseContextAffects);
        parseContextData(model, "context_goals", this::parseContextGoals);
    } catch (Exception e) {
        System.err.println("Error parsing file: " + e.getMessage());
    }
}

private void parseJSONArrayToList(JSONObject model, String key, ArrayList<String> targetList) {
    parseJSONArrayToList(model, key, targetList, null);
}

private void parseJSONArrayToList(JSONObject model, String key, ArrayList<String> targetList, Runnable postProcess) {
    try {
        JSONArray jsonArray = (JSONArray) model.get(key);
        if (jsonArray != null) {
            JSONArraytoArrayListString(jsonArray, targetList);
            if (postProcess != null) postProcess.run();
        }
    } catch (Exception e) {
        System.err.println("Error parsing JSONArray for key: " + key + " - " + e.getMessage());
    }
}

private void parseOptionalJSONObjectToHashMap(JSONObject model, String key, HashMap<String, Double> targetMap, Runnable postProcess) {
    try {
        JSONObject jsonObject = (JSONObject) model.get(key);
        if (jsonObject != null) {
            JSONObjecttoHashDouble(jsonObject, targetMap);
            if (postProcess != null) postProcess.run();
        }
    } catch (Exception e) {
        System.err.println("Error parsing JSONObject for key: " + key + " - " + e.getMessage());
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
        System.err.println("Error parsing mechanisms: " + e.getMessage());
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
            this.default_affects = new HashMap<>(this.affects);
        }
    } catch (Exception e) {
        System.err.println("Error parsing affects: " + e.getMessage());
    }
}

private void parseContextData(JSONObject model, String key, ContextParser parser) {
    try {
        JSONObject contextData = (JSONObject) model.get(key);
        if (contextData != null) {
            for (Object contextKey : contextData.keySet()) {
                parser.parse(contextKey, contextData.get(contextKey));
            }
        }
    } catch (Exception e) {
        System.err.println("Error parsing context data for key: " + key + " - " + e.getMessage());
    }
}

private void parseContextBackground(Object key, Object value) {
    try {
        String contextKey = (String) key;
        String contextValue = (String) value;
        this.context_background.add(new Tuple<>(
                new FormulaString("tmp").fromString(contextKey),
                new FormulaString("tmp").fromString(contextValue)
        ));
    } catch (Exception e) {
        System.err.println("Error parsing context background: " + e.getMessage());
    }
}

private void parseContextUtilities(Object key, Object value) {
    try {
        String contextKey = (String) key;
        JSONObject utilities = (JSONObject) value;
        VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble(utilities, utilitiesForContext);
        this.context_utilities.put(new FormulaString("tmp").fromString(contextKey), utilitiesForContext);
    } catch (Exception e) {
        System.err.println("Error parsing context utilities: " + e.getMessage());
    }
}

private void parseContextAffects(Object key, Object value) {
    try {
        String contextKey = (String) key;
        JSONObject affects = (JSONObject) value;
        VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
        for (Object affectKey : affects.keySet()) {
            JSONArray list = (JSONArray) affects.get(affectKey);
            ArrayList<Tuple<String, String>> tuples = new ArrayList<>();
            for (Object item : list) {
                JSONArray tuple = (JSONArray) item;
                tuples.add(new Tuple<>((String) tuple.get(0), (String) tuple.get(1)));
            }
            affectsForContext.put((String) affectKey, tuples);
        }
        this.context_affects.put(new FormulaString("tmp").fromString(contextKey), affectsForContext);
    } catch (Exception e) {
        System.err.println("Error parsing context affects: " + e.getMessage());
    }
}

private void parseContextGoals(Object key, Object value) {
    try {
        String contextKey = (String) key;
        JSONArray goals = (JSONArray) value;
        ArrayList<String> goalList = new ArrayList<>();
        JSONArraytoArrayListString(goals, goalList);
        this.context_goals.put(new FormulaString("tmp").fromString(contextKey), goalList);
    } catch (Exception e) {
        System.err.println("Error parsing context goals: " + e.getMessage());
    }
}

@FunctionalInterface
private interface ContextParser {
    void parse(Object key, Object value);
}