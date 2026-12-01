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
        // Silent fail for optional field
    }
}

private void parsePatients(JSONObject model) {
    try {
        JSONArray patients = (JSONArray) model.get("patients");
        if (patients != null) {
            JSONArraytoArrayListString(patients, this.patients);
        }
    } catch (Exception ignored) {
        // Silent fail for optional field
    }
}

private void parseConsequences(JSONObject model) {
    try {
        JSONArray consequences = (JSONArray) model.get("consequences");
        if (consequences != null) {
            JSONArraytoArrayListString(consequences, this.consequences);
        }
    } catch (Exception ignored) {
        // Silent fail for optional field
    }
}

private void parseMechanisms(JSONObject model) {
    try {
        JSONObject mechanisms = (JSONObject) model.get("mechanisms");
        if (mechanisms != null) {
            parseMechanismsFromObject(mechanisms);
        }
    } catch (Exception ignored) {
        // Silent fail for optional field
    }
}

private void parseMechanismsFromObject(JSONObject mechanisms) {
    for (Object key : mechanisms.keySet()) {
        String value = (String) mechanisms.get(key);
        this.mechanisms.put((String) key, createFormulaFromString(value));
    }
}

private Formula createFormulaFromString(String value) {
    return (Formula) new FormulaString("tmp").fromString(value);
}

private void parseGoalbase(JSONObject model) {
    try {
        JSONArray goalbase = (JSONArray) model.get("goalbase");
        if (goalbase != null) {
            JSONArraytoArrayListString(goalbase, this.goalbase);
            default_goals = this.goalbase;
        }
    } catch (Exception ignored) {
        // Silent fail for optional field
    }
}

private void parseAffects(JSONObject model) {
    try {
        JSONObject affects = (JSONObject) model.get("affects");
        if (affects != null) {
            parseAffectsFromObject(affects);
            default_affects = this.affects;
        }
    } catch (Exception ignored) {
        // Silent fail for optional field
    }
}

private void parseAffectsFromObject(JSONObject affects) {
    for (Object key : affects.keySet()) {
        JSONArray list = (JSONArray) affects.get(key);
        ArrayList<Tuple<String, String>> arrayl = parseTupleArray(list);
        this.affects.put((String) key, arrayl);
    }
}

private ArrayList<Tuple<String, String>> parseTupleArray(JSONArray list) {
    ArrayList<Tuple<String, String>> result = new ArrayList<>();
    for (Object item : list) {
        JSONArray tuple = (JSONArray) item;
        Tuple<String, String> newTuple = new Tuple<>(
            (String) tuple.get(0), 
            (String) tuple.get(1)
        );
        result.add(newTuple);
    }
    return result;
}

private void parseContextBackground(JSONObject model) {
    try {
        JSONObject contextBackground = (JSONObject) model.get("context_background");
        if (contextBackground != null) {
            parseContextBackgroundFromObject(contextBackground);
        }
    } catch (Exception ignored) {
        // Silent fail for optional field
    }
}

private void parseContextBackgroundFromObject(JSONObject contextBackground) {
    for (Object key : contextBackground.keySet()) {
        String value = (String) contextBackground.get(key);
        this.context_background.add(new Tuple<>(
            createFormulaFromString((String) key),
            (FormulaString) createFormulaFromString(value)
        ));
    }
}

private void parseContextUtilities(JSONObject model) {
    try {
        JSONObject contextUtilities = (JSONObject) model.get("context_utilities");
        if (contextUtilities != null) {
            parseContextUtilitiesFromObject(contextUtilities);
        }
    } catch (Exception ignored) {
        // Silent fail for optional field
    }
}

private void parseContextUtilitiesFromObject(JSONObject contextUtilities) {
    for (Object key : contextUtilities.keySet()) {
        VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
        JSONObject utilitiesForObject = (JSONObject) contextUtilities.get(key);
        JSONObjecttoVerifyHashDouble(utilitiesForObject, utilitiesForContext);
        this.context_utilities.put(
            createFormulaFromString((String) key), 
            utilitiesForContext
        );
    }
}

private void parseContextAffects(JSONObject model) {
    try {
        JSONObject contextAffects = (JSONObject) model.get("context_affects");
        if (contextAffects != null) {
            parseContextAffectsFromObject(contextAffects);
        }
    } catch (Exception ignored) {
        // Silent fail for optional field
    }
}

private void parseContextAffectsFromObject(JSONObject contextAffects) {
    for (Object key : contextAffects.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
        JSONObject affs = (JSONObject) contextAffects.get(key);
        parseAffectsForContext(affs, affectsForContext);
        this.context_affects.put(
            createFormulaFromString((String) key), 
            affectsForContext
        );
    }
}

private void parseAffectsForContext(JSONObject affs, VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext) {
    for (Object innerKey : affs.keySet()) {
        JSONArray list = (JSONArray) affs.get(innerKey);
        ArrayList<Tuple<String, String>> arrayl = parseTupleArray(list);
        affectsForContext.put((String) innerKey, arrayl);
    }
}

private void parseContextGoals(JSONObject model) {
    try {
        JSONObject contextGoals = (JSONObject) model.get("context_goals");
        if (contextGoals != null) {
            parseContextGoalsFromObject(contextGoals);
        }
    } catch (Exception ignored) {
        // Silent fail for optional field
    }
}

private void parseContextGoalsFromObject(JSONObject contextGoals) {
    for (Object key : contextGoals.keySet()) {
        JSONArray valueArray = (JSONArray) contextGoals.get(key);
        ArrayList<String> goals = new ArrayList<>();
        JSONArraytoArrayListString(valueArray, goals);
        this.context_goals.put(
            createFormulaFromString((String) key), 
            goals
        );
    }
}