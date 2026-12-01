public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    try {
        String abs_filename = MCAPLcontroller.getFilename(file);
        Object obj = parser.parse(new FileReader(abs_filename));
        JSONObject model = (JSONObject) obj;
        
        parseActions(model);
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

private void parseActions(JSONObject model) {
    safeParse(() -> {
        JSONArray actions = (JSONArray) model.get("actions");
        JSONArraytoArrayListString(actions, this.actions);
    });
}

private void parseUtilities(JSONObject model) {
    safeParse(() -> {
        JSONObject utilities = (JSONObject) model.get("utilities");
        JSONObjecttoHashDouble(utilities, this.utilities);
        default_utilities = this.utilities;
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
        JSONArraytoArrayListString(consequences, this.consequences);
    });
}

private void parseMechanisms(JSONObject model) {
    safeParse(() -> {
        JSONObject mechanisms = (JSONObject) model.get("mechanisms");
        for (Object s : mechanisms.keySet()) {
            String v = (String) mechanisms.get(s);
            this.mechanisms.put((String) s, (Formula) new FormulaString("tmp").fromString(v));
        }
    });
}

private void parseGoalbase(JSONObject model) {
    safeParse(() -> {
        JSONArray goalbase = (JSONArray) model.get("goalbase");
        JSONArraytoArrayListString(goalbase, this.goalbase);
        default_goals = this.goalbase;
    });
}

private void parseAffects(JSONObject model) {
    safeParse(() -> {
        JSONObject affects = (JSONObject) model.get("affects");
        if (affects != null) {
            processAffectsObject(affects, this.affects);
            default_affects = this.affects;
        }
    });
}

private void parseContextBackground(JSONObject model) {
    safeParse(() -> {
        JSONObject context_background = (JSONObject) model.get("context_background");
        if (context_background != null) {
            for (Object s : context_background.keySet()) {
                String v = (String) context_background.get(s);
                this.context_background.add(new Tuple<Formula, FormulaString>(
                    (Formula) new FormulaString("tmp").fromString((String) s),
                    (FormulaString) new FormulaString("tmp").fromString(v)
                ));
            }
        }
    });
}

private void parseContextUtilities(JSONObject model) {
    safeParse(() -> {
        JSONObject context_utilities = (JSONObject) model.get("context_utilities");
        if (context_utilities != null) {
            for (Object s : context_utilities.keySet()) {
                VerifyMap<String, Double> utilities_for_context = new VerifyMap<String, Double>();
                JSONObjecttoVerifyHashDouble((JSONObject) context_utilities.get(s), utilities_for_context);
                this.context_utilities.put(
                    (Formula) new FormulaString("tmp").fromString((String) s), 
                    utilities_for_context
                );
            }
        }
    });
}

private void parseContextAffects(JSONObject model) {
    safeParse(() -> {
        JSONObject context_affects = (JSONObject) model.get("context_affects");
        if (context_affects != null) {
            for (Object s : context_affects.keySet()) {
                VerifyMap<String, ArrayList<Tuple<String, String>>> affects_for_context = 
                    new VerifyMap<String, ArrayList<Tuple<String, String>>>();
                JSONObject affs = (JSONObject) context_affects.get(s);
                processAffectsObject(affs, affects_for_context);
                this.context_affects.put(
                    (Formula) new FormulaString("tmp").fromString((String) s), 
                    affects_for_context
                );
            }
        }
    });
}

private void parseContextGoals(JSONObject model) {
    safeParse(() -> {
        JSONObject context_goals = (JSONObject) model.get("context_goals");
        if (context_goals != null) {
            for (Object s : context_goals.keySet()) {
                JSONArray v = (JSONArray) context_goals.get(s);
                ArrayList<String> gs = new ArrayList<String>();
                JSONArraytoArrayListString(v, gs);
                this.context_goals.put(
                    (Formula) new FormulaString("tmp").fromString((String) s), 
                    gs
                );
            }
        }
    });
}

private void processAffectsObject(JSONObject affectsObj, Map<String, ArrayList<Tuple<String, String>>> targetMap) {
    for (Object key : affectsObj.keySet()) {
        JSONArray list = (JSONArray) affectsObj.get(key);
        ArrayList<Tuple<String, String>> arrayl = new ArrayList<Tuple<String, String>>();
        for (Object o : list) {
            JSONArray tuple = (JSONArray) o;
            Tuple<String, String> new_tuple = new Tuple<String, String>(
                (String) tuple.get(0), 
                (String) tuple.get(1)
            );
            arrayl.add(new_tuple);
        }
        targetMap.put((String) key, arrayl);
    }
}

private void processAffectsObject(JSONObject affectsObj, VerifyMap<String, ArrayList<Tuple<String, String>>> targetMap) {
    for (Object key : affectsObj.keySet()) {
        JSONArray list = (JSONArray) affectsObj.get(key);
        ArrayList<Tuple<String, String>> arrayl = new ArrayList<Tuple<String, String>>();
        for (Object o : list) {
            JSONArray tuple = (JSONArray) o;
            Tuple<String, String> new_tuple = new Tuple<String, String>(
                (String) tuple.get(0), 
                (String) tuple.get(1)
            );
            arrayl.add(new_tuple);
        }
        targetMap.put((String) key, arrayl);
    }
}

@FunctionalInterface
private interface ParseOperation {
    void execute() throws Exception;
}

private void safeParse(ParseOperation operation) {
    try {
        operation.execute();
    } catch (Exception e) {
        // Silent catch as per original implementation
    }
}