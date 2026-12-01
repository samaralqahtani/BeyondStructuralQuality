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
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parsePatients(JSONObject model) {
    try {
        JSONArray patients = (JSONArray) model.get("patients");
        if (patients != null) {
            JSONArraytoArrayListString(patients, this.patients);
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parseConsequences(JSONObject model) {
    try {
        JSONArray consequences = (JSONArray) model.get("consequences");
        if (consequences != null) {
            JSONArraytoArrayListString(consequences, this.consequences);
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parseMechanisms(JSONObject model) {
    try {
        JSONObject mechanisms = (JSONObject) model.get("mechanisms");
        if (mechanisms != null) {
            for (Object key : mechanisms.keySet()) {
                String value = (String) mechanisms.get(key);
                this.mechanisms.put((String) key, createFormulaFromString(value));
            }
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parseGoalbase(JSONObject model) {
    try {
        JSONArray goalbase = (JSONArray) model.get("goalbase");
        if (goalbase != null) {
            JSONArraytoArrayListString(goalbase, this.goalbase);
            default_goals = this.goalbase;
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parseAffects(JSONObject model) {
    try {
        JSONObject affects = (JSONObject) model.get("affects");
        if (affects != null) {
            parseAffectsMap(affects, this.affects);
            default_affects = this.affects;
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parseContextBackground(JSONObject model) {
    try {
        JSONObject contextBackground = (JSONObject) model.get("context_background");
        if (contextBackground != null) {
            for (Object key : contextBackground.keySet()) {
                String value = (String) contextBackground.get(key);
                Formula contextFormula = createFormulaFromString((String) key);
                FormulaString valueFormula = createFormulaFromString(value);
                this.context_background.add(new Tuple<>(contextFormula, valueFormula));
            }
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parseContextUtilities(JSONObject model) {
    try {
        JSONObject contextUtilities = (JSONObject) model.get("context_utilities");
        if (contextUtilities != null) {
            for (Object key : contextUtilities.keySet()) {
                VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
                JSONObject utilitiesObj = (JSONObject) contextUtilities.get(key);
                JSONObjecttoVerifyHashDouble(utilitiesObj, utilitiesForContext);
                Formula contextFormula = createFormulaFromString((String) key);
                this.context_utilities.put(contextFormula, utilitiesForContext);
            }
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parseContextAffects(JSONObject model) {
    try {
        JSONObject contextAffects = (JSONObject) model.get("context_affects");
        if (contextAffects != null) {
            for (Object key : contextAffects.keySet()) {
                VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
                JSONObject affectsObj = (JSONObject) contextAffects.get(key);
                parseAffectsMap(affectsObj, affectsForContext);
                Formula contextFormula = createFormulaFromString((String) key);
                this.context_affects.put(contextFormula, affectsForContext);
            }
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parseContextGoals(JSONObject model) {
    try {
        JSONObject contextGoals = (JSONObject) model.get("context_goals");
        if (contextGoals != null) {
            for (Object key : contextGoals.keySet()) {
                JSONArray goalsArray = (JSONArray) contextGoals.get(key);
                ArrayList<String> goalsList = new ArrayList<>();
                JSONArraytoArrayListString(goalsArray, goalsList);
                Formula contextFormula = createFormulaFromString((String) key);
                this.context_goals.put(contextFormula, goalsList);
            }
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private Formula createFormulaFromString(String formulaStr) {
    return (Formula) new FormulaString("tmp").fromString(formulaStr);
}

private void parseAffectsMap(JSONObject affectsObj, Map<String, ArrayList<Tuple<String, String>>> targetMap) {
    for (Object key : affectsObj.keySet()) {
        JSONArray list = (JSONArray) affectsObj.get(key);
        ArrayList<Tuple<String, String>> tupleList = new ArrayList<>();
        for (Object item : list) {
            JSONArray tupleArray = (JSONArray) item;
            Tuple<String, String> tuple = new Tuple<>(
                (String) tupleArray.get(0), 
                (String) tupleArray.get(1)
            );
            tupleList.add(tuple);
        }
        targetMap.put((String) key, tupleList);
    }
}