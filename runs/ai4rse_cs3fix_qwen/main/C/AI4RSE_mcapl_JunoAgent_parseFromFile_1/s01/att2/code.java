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
            for (Object s : mechanisms.keySet()) {
                String v = (String) mechanisms.get(s);
                this.mechanisms.put((String) s, (Formula) new FormulaString("tmp").fromString(v));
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
            for (Object s : affects.keySet()) {
                JSONArray list = (JSONArray) affects.get(s);
                ArrayList<Tuple<String, String>> arrayl = new ArrayList<>();
                for (Object o : list) {
                    JSONArray tuple = (JSONArray) o;
                    Tuple<String, String> new_tuple = new Tuple<>((String) tuple.get(0), (String) tuple.get(1));
                    arrayl.add(new_tuple);
                }
                this.affects.put((String) s, arrayl);
            }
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
                this.context_background.add(new Tuple<>(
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
                VerifyMap<String, Double> utilities_for_context = new VerifyMap<>();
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
            processContextAffects(context_affects);
        }
    });
}

private void processContextAffects(JSONObject context_affects) {
    for (Object s : context_affects.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> affects_for_context = new VerifyMap<>();
        JSONObject affs = (JSONObject) context_affects.get(s);
        processAffectsForContext(affs, affects_for_context);
        this.context_affects.put(
            (Formula) new FormulaString("tmp").fromString((String) s), 
            affects_for_context
        );
    }
}

private void processAffectsForContext(JSONObject affs, VerifyMap<String, ArrayList<Tuple<String, String>>> affects_for_context) {
    for (Object s1 : affs.keySet()) {
        JSONArray list = (JSONArray) affs.get(s1);
        ArrayList<Tuple<String, String>> arrayl = new ArrayList<>();
        for (Object o : list) {
            JSONArray tuple = (JSONArray) o;
            Tuple<String, String> new_tuple = new Tuple<>((String) tuple.get(0), (String) tuple.get(1));
            arrayl.add(new_tuple);
        }
        affects_for_context.put((String) s1, arrayl);
    }
}

private void parseContextGoals(JSONObject model) {
    safeParse(() -> {
        JSONObject context_goals = (JSONObject) model.get("context_goals");
        if (context_goals != null) {
            for (Object s : context_goals.keySet()) {
                JSONArray v = (JSONArray) context_goals.get(s);
                ArrayList<String> gs = new ArrayList<>();
                JSONArraytoArrayListString(v, gs);
                this.context_goals.put(
                    (Formula) new FormulaString("tmp").fromString((String) s), 
                    gs
                );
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