public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    try {
        String abs_filename = MCAPLcontroller.getFilename(file);
        Object obj = parser.parse(new FileReader(abs_filename));
        JSONObject model = (JSONObject) obj;
        
        // Parse required fields
        JSONArray actions = (JSONArray) model.get("actions");
        JSONArraytoArrayListString(actions, this.actions);
        
        // Parse optional fields
        parseUtilities(model);
        parsePatients(model);
        parseConsequences(model);
        parseMechanisms(model);
        parseGoalbase(model);
        parseAffects(model);
        parseContextBackground(model);
        parseContextUtilities(model);
        parseContextAffects(model);
        parseContextGoals(model);
        
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void parseUtilities(JSONObject model) {
    try {
        JSONObject utilities = (JSONObject) model.get("utilities");
        if (utilities != null) {
            JSONObjecttoHashDouble(utilities, this.utilities);
            default_utilities = this.utilities;
        }
    } catch (Exception ignored) {
        // Silent fail - optional field
    }
}

private void parsePatients(JSONObject model) {
    try {
        JSONArray patients = (JSONArray) model.get("patients");
        if (patients != null) {
            JSONArraytoArrayListString(patients, this.patients);
        }
    } catch (Exception ignored) {
        // Silent fail - optional field
    }
}

private void parseConsequences(JSONObject model) {
    try {
        JSONArray consequences = (JSONArray) model.get("consequences");
        if (consequences != null) {
            JSONArraytoArrayListString(consequences, this.consequences);
        }
    } catch (Exception ignored) {
        // Silent fail - optional field
    }
}

private void parseMechanisms(JSONObject model) {
    try {
        JSONObject mechanisms = (JSONObject) model.get("mechanisms");
        if (mechanisms != null) {
            parseMechanismsEntries(mechanisms);
        }
    } catch (Exception ignored) {
        // Silent fail - optional field
    }
}

private void parseMechanismsEntries(JSONObject mechanisms) {
    for (Object key : mechanisms.keySet()) {
        String value = (String) mechanisms.get(key);
        this.mechanisms.put((String) key, 
            (Formula) new FormulaString("tmp").fromString(value));
    }
}

private void parseGoalbase(JSONObject model) {
    try {
        JSONArray goalbase = (JSONArray) model.get("goalbase");
        if (goalbase != null) {
            JSONArraytoArrayListString(goalbase, this.goalbase);
            default_goals = this.goalbase;
        }
    } catch (Exception ignored) {
        // Silent fail - optional field
    }
}

private void parseAffects(JSONObject model) {
    try {
        JSONObject affects = (JSONObject) model.get("affects");
        if (affects != null) {
            parseAffectsEntries(affects);
            default_affects = this.affects;
        }
    } catch (Exception ignored) {
        // Silent fail - optional field
    }
}

private void parseAffectsEntries(JSONObject affects) {
    for (Object key : affects.keySet()) {
        JSONArray list = (JSONArray) affects.get(key);
        ArrayList<Tuple<String, String>> arrayList = createTupleList(list);
        this.affects.put((String) key, arrayList);
    }
}

private ArrayList<Tuple<String, String>> createTupleList(JSONArray list) {
    ArrayList<Tuple<String, String>> arrayList = new ArrayList<>();
    for (Object item : list) {
        JSONArray tuple = (JSONArray) item;
        Tuple<String, String> newTuple = new Tuple<>(
            (String) tuple.get(0), 
            (String) tuple.get(1)
        );
        arrayList.add(newTuple);
    }
    return arrayList;
}

private void parseContextBackground(JSONObject model) {
    try {
        JSONObject contextBackground = (JSONObject) model.get("context_background");
        if (contextBackground != null) {
            parseContextBackgroundEntries(contextBackground);
        }
    } catch (Exception ignored) {
        // Silent fail - optional field
    }
}

private void parseContextBackgroundEntries(JSONObject contextBackground) {
    for (Object key : contextBackground.keySet()) {
        String value = (String) contextBackground.get(key);
        this.context_background.add(new Tuple<>(
            (Formula) new FormulaString("tmp").fromString((String) key),
            (FormulaString) new FormulaString("tmp").fromString(value)
        ));
    }
}

private void parseContextUtilities(JSONObject model) {
    try {
        JSONObject contextUtilities = (JSONObject) model.get("context_utilities");
        if (contextUtilities != null) {
            parseContextUtilitiesEntries(contextUtilities);
        }
    } catch (Exception ignored) {
        // Silent fail - optional field
    }
}

private void parseContextUtilitiesEntries(JSONObject contextUtilities) {
    for (Object key : contextUtilities.keySet()) {
        VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble(
            (JSONObject) contextUtilities.get(key), 
            utilitiesForContext
        );
        this.context_utilities.put(
            (Formula) new FormulaString("tmp").fromString((String) key), 
            utilitiesForContext
        );
    }
}

private void parseContextAffects(JSONObject model) {
    try {
        JSONObject contextAffects = (JSONObject) model.get("context_affects");
        if (contextAffects != null) {
            parseContextAffectsEntries(contextAffects);
        }
    } catch (Exception ignored) {
        // Silent fail - optional field
    }
}

private void parseContextAffectsEntries(JSONObject contextAffects) {
    for (Object key : contextAffects.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = 
            new VerifyMap<>();
        
        JSONObject affs = (JSONObject) contextAffects.get(key);
        parseInnerAffects(affs, affectsForContext);
        
        this.context_affects.put(
            (Formula) new FormulaString("tmp").fromString((String) key), 
            affectsForContext
        );
    }
}

private void parseInnerAffects(JSONObject affs, 
                               VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext) {
    for (Object innerKey : affs.keySet()) {
        JSONArray list = (JSONArray) affs.get(innerKey);
        ArrayList<Tuple<String, String>> arrayList = createTupleList(list);
        affectsForContext.put((String) innerKey, arrayList);
    }
}

private void parseContextGoals(JSONObject model) {
    try {
        JSONObject contextGoals = (JSONObject) model.get("context_goals");
        if (contextGoals != null) {
            parseContextGoalsEntries(contextGoals);
        }
    } catch (Exception ignored) {
        // Silent fail - optional field
    }
}

private void parseContextGoalsEntries(JSONObject contextGoals) {
    for (Object key : contextGoals.keySet()) {
        JSONArray value = (JSONArray) contextGoals.get(key);
        ArrayList<String> goals = new ArrayList<>();
        JSONArraytoArrayListString(value, goals);
        this.context_goals.put(
            (Formula) new FormulaString("tmp").fromString((String) key), 
            goals
        );
    }
}