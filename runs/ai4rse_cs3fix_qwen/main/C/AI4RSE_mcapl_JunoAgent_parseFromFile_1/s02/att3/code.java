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
    safeParse(() -> {
        JSONObject utilities = (JSONObject) model.get("utilities");
        if (utilities != null) {
            JSONObjecttoHashDouble(utilities, this.utilities);
            default_utilities = this.utilities;
        }
    });
}

private void parsePatients(JSONObject model) {
    safeParse(() -> {
        JSONArray patients = (JSONArray) model.get("patients");
        if (patients != null) {
            JSONArraytoArrayListString(patients, this.patients);
        }
    });
}

private void parseConsequences(JSONObject model) {
    safeParse(() -> {
        JSONArray consequences = (JSONArray) model.get("consequences");
        if (consequences != null) {
            JSONArraytoArrayListString(consequences, this.consequences);
        }
    });
}

private void parseMechanisms(JSONObject model) {
    safeParse(() -> {
        JSONObject mechanisms = (JSONObject) model.get("mechanisms");
        if (mechanisms != null) {
            for (Object key : mechanisms.keySet()) {
                String value = (String) mechanisms.get(key);
                this.mechanisms.put((String) key, createFormulaFromString(value));
            }
        }
    });
}

private void parseGoalbase(JSONObject model) {
    safeParse(() -> {
        JSONArray goalbase = (JSONArray) model.get("goalbase");
        if (goalbase != null) {
            JSONArraytoArrayListString(goalbase, this.goalbase);
            default_goals = this.goalbase;
        }
    });
}

private void parseAffects(JSONObject model) {
    safeParse(() -> {
        JSONObject affects = (JSONObject) model.get("affects");
        if (affects != null) {
            for (Object key : affects.keySet()) {
                JSONArray list = (JSONArray) affects.get(key);
                ArrayList<Tuple<String, String>> arrayl = parseTupleArray(list);
                this.affects.put((String) key, arrayl);
            }
            default_affects = this.affects;
        }
    });
}

private void parseContextBackground(JSONObject model) {
    safeParse(() -> {
        JSONObject contextBackground = (JSONObject) model.get("context_background");
        if (contextBackground != null) {
            for (Object key : contextBackground.keySet()) {
                String value = (String) contextBackground.get(key);
                this.context_background.add(new Tuple<>(
                    createFormulaFromString((String) key),
                    (FormulaString) createFormulaFromString(value)
                ));
            }
        }
    });
}

private void parseContextUtilities(JSONObject model) {
    safeParse(() -> {
        JSONObject contextUtilities = (JSONObject) model.get("context_utilities");
        if (contextUtilities != null) {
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
    });
}

private void parseContextAffects(JSONObject model) {
    safeParse(() -> {
        JSONObject contextAffects = (JSONObject) model.get("context_affects");
        if (contextAffects != null) {
            for (Object key : contextAffects.keySet()) {
                VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
                JSONObject affs = (JSONObject) contextAffects.get(key);
                for (Object innerKey : affs.keySet()) {
                    JSONArray list = (JSONArray) affs.get(innerKey);
                    ArrayList<Tuple<String, String>> arrayl = parseTupleArray(list);
                    affectsForContext.put((String) innerKey, arrayl);
                }
                this.context_affects.put(
                    createFormulaFromString((String) key), 
                    affectsForContext
                );
            }
        }
    });
}

private void parseContextGoals(JSONObject model) {
    safeParse(() -> {
        JSONObject contextGoals = (JSONObject) model.get("context_goals");
        if (contextGoals != null) {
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
    });
}

private Formula createFormulaFromString(String value) {
    return (Formula) new FormulaString("tmp").fromString(value);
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

private void safeParse(Runnable parser) {
    try {
        parser.run();
    } catch (Exception ignored) {
        // Silent fail for optional field
    }
}