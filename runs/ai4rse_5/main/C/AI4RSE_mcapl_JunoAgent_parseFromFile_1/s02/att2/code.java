public void parseFromFile(String file) {
    try {
        String absoluteFilename = MCAPLcontroller.getFilename(file);
        JSONParser parser = new JSONParser();

        try (FileReader reader = new FileReader(absoluteFilename)) {
            JSONObject model = (JSONObject) parser.parse(reader);

            JSONArraytoArrayListString((JSONArray) model.get("actions"), actions);

            parseOptional(() -> loadUtilities(model));
            parseOptional(() -> loadPatients(model));
            parseOptional(() -> loadConsequences(model));
            parseOptional(() -> loadMechanisms(model));
            parseOptional(() -> loadGoals(model));
            parseOptional(() -> loadAffects(model));
            parseOptional(() -> loadContextBackground(model));
            parseOptional(() -> loadContextUtilities(model));
            parseOptional(() -> loadContextAffects(model));
            parseOptional(() -> loadContextGoals(model));
        }
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void parseOptional(Runnable sectionParser) {
    try {
        sectionParser.run();
    } catch (Exception ignored) {
        // Optional sections may be absent or malformed.
    }
}

private void loadUtilities(JSONObject model) {
    JSONObject modelUtilities = (JSONObject) model.get("utilities");
    JSONObjecttoHashDouble(modelUtilities, utilities);
    default_utilities = utilities;
}

private void loadPatients(JSONObject model) {
    JSONArray modelPatients = (JSONArray) model.get("patients");
    if (modelPatients != null) {
        JSONArraytoArrayListString(modelPatients, patients);
    }
}

private void loadConsequences(JSONObject model) {
    JSONArraytoArrayListString(
            (JSONArray) model.get("consequences"),
            consequences);
}

private void loadMechanisms(JSONObject model) {
    JSONObject modelMechanisms = (JSONObject) model.get("mechanisms");
    if (modelMechanisms == null) {
        return;
    }

    for (Object key : modelMechanisms.keySet()) {
        mechanisms.put(
                (String) key,
                parseFormula(modelMechanisms.get(key)));
    }
}

private void loadGoals(JSONObject model) {
    JSONArraytoArrayListString(
            (JSONArray) model.get("goalbase"),
            goalbase);
    default_goals = goalbase;
}

private void loadAffects(JSONObject model) {
    JSONObject modelAffects = (JSONObject) model.get("affects");
    if (modelAffects != null) {
        populateAffects(modelAffects, affects);
    }
    default_affects = affects;
}

private void loadContextBackground(JSONObject model) {
    JSONObject modelBackground =
            (JSONObject) model.get("context_background");

    if (modelBackground == null) {
        return;
    }

    for (Object key : modelBackground.keySet()) {
        context_background.add(new Tuple<>(
                parseFormula(key),
                parseFormulaString(modelBackground.get(key))));
    }
}

private void loadContextUtilities(JSONObject model) {
    JSONObject modelUtilities =
            (JSONObject) model.get("context_utilities");

    if (modelUtilities == null) {
        return;
    }

    for (Object key : modelUtilities.keySet()) {
        VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble(
                (JSONObject) modelUtilities.get(key),
                utilitiesForContext);
        context_utilities.put(
                parseFormula(key),
                utilitiesForContext);
    }
}

private void loadContextAffects(JSONObject model) {
    JSONObject modelAffects =
            (JSONObject) model.get("context_affects");

    if (modelAffects == null) {
        return;
    }

    for (Object key : modelAffects.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext =
                new VerifyMap<>();

        populateAffects(
                (JSONObject) modelAffects.get(key),
                affectsForContext);

        context_affects.put(
                parseFormula(key),
                affectsForContext);
    }
}

private void loadContextGoals(JSONObject model) {
    JSONObject modelGoals =
            (JSONObject) model.get("context_goals");

    if (modelGoals == null) {
        return;
    }

    for (Object key : modelGoals.keySet()) {
        ArrayList<String> goalsForContext = new ArrayList<>();
        JSONArraytoArrayListString(
                (JSONArray) modelGoals.get(key),
                goalsForContext);
        context_goals.put(
                parseFormula(key),
                goalsForContext);
    }
}

private void populateAffects(
        JSONObject source,
        Map<String, ArrayList<Tuple<String, String>>> destination) {

    for (Object key : source.keySet()) {
        destination.put(
                (String) key,
                parseAffectList((JSONArray) source.get(key)));
    }
}

private ArrayList<Tuple<String, String>> parseAffectList(JSONArray values) {
    ArrayList<Tuple<String, String>> result = new ArrayList<>();

    for (Object value : values) {
        JSONArray tuple = (JSONArray) value;
        result.add(new Tuple<>(
                (String) tuple.get(0),
                (String) tuple.get(1)));
    }

    return result;
}

private Formula parseFormula(Object value) {
    return (Formula) new FormulaString("tmp")
            .fromString((String) value);
}

private FormulaString parseFormulaString(Object value) {
    return (FormulaString) new FormulaString("tmp")
            .fromString((String) value);
}