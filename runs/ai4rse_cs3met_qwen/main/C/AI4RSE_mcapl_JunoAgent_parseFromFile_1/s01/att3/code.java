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
                String formulaStr = (String) mechanisms.get(key);
                Formula formula = new FormulaString("tmp").fromString(formulaStr);
                this.mechanisms.put((String) key, formula);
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
        JSONObject affectsObj = (JSONObject) model.get("affects");
        if (affectsObj != null) {
            parseAffectsObject(affectsObj, this.affects);
            default_affects = this.affects;
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parseAffectsObject(JSONObject affectsObj, Map<String, ArrayList<Tuple<String, String>>> targetMap) {
    for (Object key : affectsObj.keySet()) {
        JSONArray list = (JSONArray) affectsObj.get(key);
        ArrayList<Tuple<String, String>> tuples = createTupleList(list);
        targetMap.put((String) key, tuples);
    }
}

private ArrayList<Tuple<String, String>> createTupleList(JSONArray jsonArray) {
    ArrayList<Tuple<String, String>> result = new ArrayList<>();
    for (Object item : jsonArray) {
        JSONArray tupleArray = (JSONArray) item;
        Tuple<String, String> tuple = new Tuple<>(
            (String) tupleArray.get(0), 
            (String) tupleArray.get(1)
        );
        result.add(tuple);
    }
    return result;
}

private void parseContextBackground(JSONObject model) {
    try {
        JSONObject contextBackground = (JSONObject) model.get("context_background");
        if (contextBackground != null) {
            for (Object key : contextBackground.keySet()) {
                String conditionStr = (String) key;
                String formulaStr = (String) contextBackground.get(key);
                
                Formula condition = new FormulaString("tmp").fromString(conditionStr);
                FormulaString formula = (FormulaString) new FormulaString("tmp").fromString(formulaStr);
                
                this.context_background.add(new Tuple<>(condition, formula));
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
                String contextStr = (String) key;
                JSONObject utilitiesObj = (JSONObject) contextUtilities.get(key);
                
                Formula contextFormula = new FormulaString("tmp").fromString(contextStr);
                VerifyMap<String, Double> utilitiesMap = new VerifyMap<>();
                
                JSONObjecttoVerifyHashDouble(utilitiesObj, utilitiesMap);
                this.context_utilities.put(contextFormula, utilitiesMap);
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
            for (Object contextKey : contextAffects.keySet()) {
                String contextStr = (String) contextKey;
                JSONObject affectsForContext = (JSONObject) contextAffects.get(contextKey);
                
                Formula contextFormula = new FormulaString("tmp").fromString(contextStr);
                VerifyMap<String, ArrayList<Tuple<String, String>>> affectsMap = new VerifyMap<>();
                
                parseAffectsObject(affectsForContext, affectsMap);
                this.context_affects.put(contextFormula, affectsMap);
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
                String contextStr = (String) key;
                JSONArray goalsArray = (JSONArray) contextGoals.get(key);
                
                Formula contextFormula = new FormulaString("tmp").fromString(contextStr);
                ArrayList<String> goalsList = new ArrayList<>();
                
                JSONArraytoArrayListString(goalsArray, goalsList);
                this.context_goals.put(contextFormula, goalsList);
            }
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}