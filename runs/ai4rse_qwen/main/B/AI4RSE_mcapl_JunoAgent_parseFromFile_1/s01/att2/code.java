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
        // Ignore parsing errors
    }
}

private void parsePatients(JSONObject model) {
    try {
        JSONArray patients = (JSONArray) model.get("patients");
        if (patients != null) {
            JSONArraytoArrayListString(patients, this.patients);
        }
    } catch (Exception e) {
        // Ignore parsing errors
    }
}

private void parseConsequences(JSONObject model) {
    try {
        JSONArray consequences = (JSONArray) model.get("consequences");
        if (consequences != null) {
            JSONArraytoArrayListString(consequences, this.consequences);
        }
    } catch (Exception e) {
        // Ignore parsing errors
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
        // Ignore parsing errors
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
        // Ignore parsing errors
    }
}

private void parseAffects(JSONObject model) {
    try {
        JSONObject affects = (JSONObject) model.get("affects");
        if (affects != null) {
            for (Object key : affects.keySet()) {
                JSONArray list = (JSONArray) affects.get(key);
                ArrayList<Tuple<String, String>> arrayl = createTupleList(list);
                this.affects.put((String) key, arrayl);
            }
            default_affects = this.affects;
        }
    } catch (Exception e) {
        // Ignore parsing errors
    }
}

private void parseContextBackground(JSONObject model) {
    try {
        JSONObject context_background = (JSONObject) model.get("context_background");
        if (context_background != null) {
            for (Object key : context_background.keySet()) {
                String value = (String) context_background.get(key);
                Formula contextFormula = new FormulaString("tmp").fromString((String) key);
                FormulaString valueFormula = (FormulaString) new FormulaString("tmp").fromString(value);
                this.context_background.add(new Tuple<>(contextFormula, valueFormula));
            }
        }
    } catch (Exception e) {
        // Ignore parsing errors
    }
}

private void parseContextUtilities(JSONObject model) {
    try {
        JSONObject context_utilities = (JSONObject) model.get("context_utilities");
        if (context_utilities != null) {
            for (Object key : context_utilities.keySet()) {
                VerifyMap<String, Double> utilities_for_context = new VerifyMap<>();
                JSONObject utilitiesObj = (JSONObject) context_utilities.get(key);
                JSONObjecttoVerifyHashDouble(utilitiesObj, utilities_for_context);
                Formula contextFormula = new FormulaString("tmp").fromString((String) key);
                this.context_utilities.put(contextFormula, utilities_for_context);
            }
        }
    } catch (Exception e) {
        // Ignore parsing errors
    }
}

private void parseContextAffects(JSONObject model) {
    try {
        JSONObject context_affects = (JSONObject) model.get("context_affects");
        if (context_affects != null) {
            for (Object contextKey : context_affects.keySet()) {
                VerifyMap<String, ArrayList<Tuple<String, String>>> affects_for_context = new VerifyMap<>();
                JSONObject affs = (JSONObject) context_affects.get(contextKey);
                
                for (Object affectKey : affs.keySet()) {
                    JSONArray list = (JSONArray) affs.get(affectKey);
                    ArrayList<Tuple<String, String>> arrayl = createTupleList(list);
                    affects_for_context.put((String) affectKey, arrayl);
                }
                
                Formula contextFormula = new FormulaString("tmp").fromString((String) contextKey);
                this.context_affects.put(contextFormula, affects_for_context);
            }
        }
    } catch (Exception e) {
        // Ignore parsing errors
    }
}

private void parseContextGoals(JSONObject model) {
    try {
        JSONObject context_goals = (JSONObject) model.get("context_goals");
        if (context_goals != null) {
            for (Object key : context_goals.keySet()) {
                JSONArray goalArray = (JSONArray) context_goals.get(key);
                ArrayList<String> goals = new ArrayList<>();
                JSONArraytoArrayListString(goalArray, goals);
                Formula contextFormula = new FormulaString("tmp").fromString((String) key);
                this.context_goals.put(contextFormula, goals);
            }
        }
    } catch (Exception e) {
        // Ignore parsing errors
    }
}

private ArrayList<Tuple<String, String>> createTupleList(JSONArray list) {
    ArrayList<Tuple<String, String>> result = new ArrayList<>();
    for (Object item : list) {
        JSONArray tupleArray = (JSONArray) item;
        Tuple<String, String> tuple = new Tuple<>(
            (String) tupleArray.get(0), 
            (String) tupleArray.get(1)
        );
        result.add(tuple);
    }
    return result;
}