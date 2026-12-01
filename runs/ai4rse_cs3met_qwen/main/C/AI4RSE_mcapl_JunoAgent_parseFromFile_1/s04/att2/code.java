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
                this.mechanisms.put((String) key, 
                    (Formula) new FormulaString("tmp").fromString(value));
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
            for (Object key : affects.keySet()) {
                JSONArray list = (JSONArray) affects.get(key);
                ArrayList<Tuple<String, String>> arrayList = new ArrayList<>();
                
                for (Object item : list) {
                    JSONArray tuple = (JSONArray) item;
                    Tuple<String, String> newTuple = new Tuple<>(
                        (String) tuple.get(0), 
                        (String) tuple.get(1)
                    );
                    arrayList.add(newTuple);
                }
                
                this.affects.put((String) key, arrayList);
            }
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
                this.context_background.add(new Tuple<>(
                    (Formula) new FormulaString("tmp").fromString((String) key),
                    (FormulaString) new FormulaString("tmp").fromString(value)
                ));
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
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parseContextAffects(JSONObject model) {
    try {
        JSONObject contextAffects = (JSONObject) model.get("context_affects");
        if (contextAffects != null) {
            for (Object key : contextAffects.keySet()) {
                VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = 
                    new VerifyMap<>();
                
                JSONObject affs = (JSONObject) contextAffects.get(key);
                for (Object innerKey : affs.keySet()) {
                    JSONArray list = (JSONArray) affs.get(innerKey);
                    ArrayList<Tuple<String, String>> arrayList = new ArrayList<>();
                    
                    for (Object item : list) {
                        JSONArray tuple = (JSONArray) item;
                        Tuple<String, String> newTuple = new Tuple<>(
                            (String) tuple.get(0), 
                            (String) tuple.get(1)
                        );
                        arrayList.add(newTuple);
                    }
                    
                    affectsForContext.put((String) innerKey, arrayList);
                }
                
                this.context_affects.put(
                    (Formula) new FormulaString("tmp").fromString((String) key), 
                    affectsForContext
                );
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
                JSONArray value = (JSONArray) contextGoals.get(key);
                ArrayList<String> goals = new ArrayList<>();
                JSONArraytoArrayListString(value, goals);
                this.context_goals.put(
                    (Formula) new FormulaString("tmp").fromString((String) key), 
                    goals
                );
            }
        }
    } catch (Exception e) {
        // Silent fail - optional field
    }
}