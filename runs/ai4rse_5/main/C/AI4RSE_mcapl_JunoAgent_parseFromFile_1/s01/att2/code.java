public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    String filename = MCAPLcontroller.getFilename(file);

    try (FileReader reader = new FileReader(filename)) {
        JSONObject model = (JSONObject) parser.parse(reader);

        JSONArraytoArrayListString((JSONArray) model.get("actions"), actions);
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
        JSONObject values = (JSONObject) model.get("utilities");
        JSONObjecttoHashDouble(values, utilities);
        default_utilities = utilities;
    } catch (Exception ignored) {
        // Utilities are optional.
    }
}

private void parsePatients(JSONObject model) {
    try {
        JSONArray values = (JSONArray) model.get("patients");
        if (values != null) {
            JSONArraytoArrayListString(values, patients);
        }
    } catch (Exception ignored) {
        // Patients are optional.
    }
}

private void parseConsequences(JSONObject model) {
    try {
        JSONArray values = (JSONArray) model.get("consequences");
        JSONArraytoArrayListString(values, consequences);
    } catch (Exception ignored) {
        // Consequences are optional.
    }
}

private void parseMechanisms(JSONObject model) {
    try {
        JSONObject values = (JSONObject) model.get("mechanisms");
        for (Object key : values.keySet()) {
            mechanisms.put(
                    (String) key,
                    parseFormula((String) values.get(key)));
        }
    } catch (Exception ignored) {
        // Mechanisms are optional.
    }
}

private void parseGoalbase(JSONObject model) {
    try {
        JSONArray values = (JSONArray) model.get("goalbase");
        JSONArraytoArrayListString(values, goalbase);
        default_goals = goalbase;
    } catch (Exception ignored) {
        // The goalbase is optional.
    }
}

private void parseAffects(JSONObject model) {
    try {
        JSONObject values = (JSONObject) model.get("affects");
        if (values != null) {
            populateAffects(values, affects);
        }
        default_affects = affects;
    } catch (Exception ignored) {
        // Affects are optional.
    }
}

private void parseContextBackground(JSONObject model) {
    try {
        JSONObject values = (JSONObject) model.get("context_background");
        if (values == null) {
            return;
        }

        for (Object key : values.keySet()) {
            context_background.add(new Tuple<Formula, FormulaString>(
                    parseFormula((String) key),
                    parseFormulaString((String) values.get(key))));
        }
    } catch (Exception ignored) {
        // Context-specific background is optional.
    }
}

private void parseContextUtilities(JSONObject model) {
    try {
        JSONObject contexts = (JSONObject) model.get("context_utilities");
        if (contexts == null) {
            return;
        }

        for (Object key : contexts.keySet()) {
            VerifyMap<String, Double> values = new VerifyMap<String, Double>();
            JSONObjecttoVerifyHashDouble(
                    (JSONObject) contexts.get(key),
                    values);
            context_utilities.put(parseFormula((String) key), values);
        }
    } catch (Exception ignored) {
        // Context-specific utilities are optional.
    }
}

private void parseContextAffects(JSONObject model) {
    try {
        JSONObject contexts = (JSONObject) model.get("context_affects");
        if (contexts == null) {
            return;
        }

        for (Object key : contexts.keySet()) {
            VerifyMap<String, ArrayList<Tuple<String, String>>> values =
                    new VerifyMap<String, ArrayList<Tuple<String, String>>>();
            populateAffects((JSONObject) contexts.get(key), values);
            context_affects.put(parseFormula((String) key), values);
        }
    } catch (Exception ignored) {
        // Context-specific affects are optional.
    }
}

private void parseContextGoals(JSONObject model) {
    try {
        JSONObject contexts = (JSONObject) model.get("context_goals");
        if (contexts == null) {
            return;
        }

        for (Object key : contexts.keySet()) {
            ArrayList<String> values = new ArrayList<String>();
            JSONArraytoArrayListString(
                    (JSONArray) contexts.get(key),
                    values);
            context_goals.put(parseFormula((String) key), values);
        }
    } catch (Exception ignored) {
        // Context-specific goals are optional.
    }
}

private void populateAffects(
        JSONObject source,
        Map<String, ArrayList<Tuple<String, String>>> destination) {
    for (Object key : source.keySet()) {
        destination.put(
                (String) key,
                parseAffectTuples((JSONArray) source.get(key)));
    }
}

private ArrayList<Tuple<String, String>> parseAffectTuples(JSONArray values) {
    ArrayList<Tuple<String, String>> tuples =
            new ArrayList<Tuple<String, String>>();

    for (Object value : values) {
        JSONArray tuple = (JSONArray) value;
        tuples.add(new Tuple<String, String>(
                (String) tuple.get(0),
                (String) tuple.get(1)));
    }

    return tuples;
}

private Formula parseFormula(String value) {
    return (Formula) new FormulaString("tmp").fromString(value);
}

private FormulaString parseFormulaString(String value) {
    return (FormulaString) new FormulaString("tmp").fromString(value);
}