public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    try {
        String abs_filename = MCAPLcontroller.getFilename(file);
        Object obj = parser.parse(new FileReader(abs_filename));
        JSONObject model = (JSONObject) obj;
        
        // Parse required fields
        JSONArray actionsArray = (JSONArray) model.get("actions");
        JSONArraytoArrayListString(actionsArray, this.actions);
        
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
        JSONArray patientsArray = (JSONArray) model.get("patients");
        if (patientsArray != null) {
            JSONArraytoArrayListString(patientsArray, this.patients);
        }
    });
}

private void parseConsequences(JSONObject model) {
    safeParse(() -> {
        JSONArray consequencesArray = (JSONArray) model.get("consequences");
        if (consequencesArray != null) {
            JSONArraytoArrayListString(consequencesArray, this.consequences);
        }
    });
}

private void parseMechanisms(JSONObject model) {
    safeParse(() -> {
        JSONObject mechanisms = (JSONObject) model.get("mechanisms");
        if (mechanisms != null) {
            for (Object key : mechanisms.keySet()) {
                String value = (String) mechanisms.get(key);
                this.mechanisms.put((String) key, 
                    (Formula) new FormulaString("tmp").fromString(value));
            }
        }
    });
}

private void parseGoalbase(JSONObject model) {
    safeParse(() -> {
        JSONArray goalbaseArray = (JSONArray) model.get("goalbase");
        if (goalbaseArray != null) {
            JSONArraytoArrayListString(goalbaseArray, this.goalbase);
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
                ArrayList<Tuple<String, String>> arrayList = new ArrayList<>();
                
                for (Object o : list) {
                    JSONArray tuple = (JSONArray) o;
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
    });
}

private void parseContextBackground(JSONObject model) {
    safeParse(() -> {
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
    });
}

private void parseContextUtilities(JSONObject model) {
    safeParse(() -> {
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
    });
}

private void parseContextAffects(JSONObject model) {
    safeParse(() -> {
        JSONObject contextAffects = (JSONObject) model.get("context_affects");
        if (contextAffects != null) {
            for (Object key : contextAffects.keySet()) {
                VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = 
                    new VerifyMap<>();
                JSONObject affs = (JSONObject) contextAffects.get(key);
                
                for (Object innerKey : affs.keySet()) {
                    JSONArray list = (JSONArray) affs.get(innerKey);
                    ArrayList<Tuple<String, String>> arrayList = new ArrayList<>();
                    
                    for (Object o : list) {
                        JSONArray tuple = (JSONArray) o;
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
    });
}

private void parseContextGoals(JSONObject model) {
    safeParse(() -> {
        JSONObject contextGoals = (JSONObject) model.get("context_goals");
        if (contextGoals != null) {
            for (Object key : contextGoals.keySet()) {
                JSONArray valueArray = (JSONArray) contextGoals.get(key);
                ArrayList<String> goalsList = new ArrayList<>();
                JSONArraytoArrayListString(valueArray, goalsList);
                this.context_goals.put(
                    (Formula) new FormulaString("tmp").fromString((String) key), 
                    goalsList
                );
            }
        }
    });
}

private void safeParse(Runnable parser) {
    try {
        parser.run();
    } catch (Exception e) {
        // Silent fail - optional field
    }
}