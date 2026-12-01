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
                String formulaStr = (String) mechanisms.get(key);
                this.mechanisms.put((String) key, createFormula(formulaStr));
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
            parseAffectsMap(affects, this.affects);
            default_affects = this.affects;
        }
    });
}

private void parseContextBackground(JSONObject model) {
    safeParse(() -> {
        JSONObject contextBackground = (JSONObject) model.get("context_background");
        if (contextBackground != null) {
            for (Object key : contextBackground.keySet()) {
                String condition = (String) key;
                String formulaStr = (String) contextBackground.get(key);
                this.context_background.add(new Tuple<>(
                    createFormula(condition),
                    createFormulaString(formulaStr)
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
                String condition = (String) key;
                VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
                JSONObjecttoVerifyHashDouble((JSONObject) contextUtilities.get(key), utilitiesForContext);
                this.context_utilities.put(createFormula(condition), utilitiesForContext);
            }
        }
    });
}

private void parseContextAffects(JSONObject model) {
    safeParse(() -> {
        JSONObject contextAffects = (JSONObject) model.get("context_affects");
        if (contextAffects != null) {
            for (Object key : contextAffects.keySet()) {
                String condition = (String) key;
                VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
                JSONObject affs = (JSONObject) contextAffects.get(key);
                parseAffectsMap(affs, affectsForContext);
                this.context_affects.put(createFormula(condition), affectsForContext);
            }
        }
    });
}

private void parseContextGoals(JSONObject model) {
    safeParse(() -> {
        JSONObject contextGoals = (JSONObject) model.get("context_goals");
        if (contextGoals != null) {
            for (Object key : contextGoals.keySet()) {
                String condition = (String) key;
                JSONArray goalsArray = (JSONArray) contextGoals.get(key);
                ArrayList<String> goals = new ArrayList<>();
                JSONArraytoArrayListString(goalsArray, goals);
                this.context_goals.put(createFormula(condition), goals);
            }
        }
    });
}

private void safeParse(Runnable parser) {
    try {
        parser.run();
    } catch (Exception e) {
        // Silently ignore parsing errors
    }
}

private Formula createFormula(String formulaStr) {
    return new FormulaString("tmp").fromString(formulaStr);
}

private FormulaString createFormulaString(String formulaStr) {
    return (FormulaString) new FormulaString("tmp").fromString(formulaStr);
}

private void parseAffectsMap(JSONObject jsonObject, Map<String, ArrayList<Tuple<String, String>>> resultMap) {
    for (Object key : jsonObject.keySet()) {
        JSONArray list = (JSONArray) jsonObject.get(key);
        ArrayList<Tuple<String, String>> arrayList = new ArrayList<>();
        for (Object item : list) {
            JSONArray tupleArray = (JSONArray) item;
            Tuple<String, String> tuple = new Tuple<>(
                (String) tupleArray.get(0), 
                (String) tupleArray.get(1)
            );
            arrayList.add(tuple);
        }
        resultMap.put((String) key, arrayList);
    }
}