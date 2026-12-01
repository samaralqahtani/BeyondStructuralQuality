public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    String absoluteFilename = MCAPLcontroller.getFilename(file);

    try (FileReader reader = new FileReader(absoluteFilename)) {
        JSONObject model = (JSONObject) parser.parse(reader);

        JSONArraytoArrayListString((JSONArray) model.get("actions"), this.actions);

        loadOptional(model, this::loadUtilities);
        loadOptional(model, this::loadPatients);
        loadOptional(model, this::loadConsequences);
        loadOptional(model, this::loadMechanisms);
        loadOptional(model, this::loadGoalbase);
        loadOptional(model, this::loadAffects);
        loadOptional(model, this::loadContextBackground);
        loadOptional(model, this::loadContextUtilities);
        loadOptional(model, this::loadContextAffects);
        loadOptional(model, this::loadContextGoals);
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void loadUtilities(JSONObject model) {
    JSONObject utilities = (JSONObject) model.get("utilities");
    JSONObjecttoHashDouble(utilities, this.utilities);
    this.default_utilities = this.utilities;
}

private void loadPatients(JSONObject model) {
    JSONArray patients = (JSONArray) model.get("patients");
    if (patients != null) {
        JSONArraytoArrayListString(patients, this.patients);
    }
}

private void loadConsequences(JSONObject model) {
    JSONArray consequences = (JSONArray) model.get("consequences");
    JSONArraytoArrayListString(consequences, this.consequences);
}

private void loadMechanisms(JSONObject model) {
    JSONObject mechanisms = (JSONObject) model.get("mechanisms");

    for (Object key : mechanisms.keySet()) {
        String mechanism = (String) mechanisms.get(key);
        this.mechanisms.put((String) key, parseFormula(mechanism));
    }
}

private void loadGoalbase(JSONObject model) {
    JSONArray goalbase = (JSONArray) model.get("goalbase");
    JSONArraytoArrayListString(goalbase, this.goalbase);
    this.default_goals = this.goalbase;
}

private void loadAffects(JSONObject model) {
    JSONObject affects = (JSONObject) model.get("affects");

    if (affects != null) {
        for (Object key : affects.keySet()) {
            JSONArray values = (JSONArray) affects.get(key);
            this.affects.put((String) key, parseAffectList(values));
        }
    }

    this.default_affects = this.affects;
}

private void loadContextBackground(JSONObject model) {
    JSONObject contextBackground = (JSONObject) model.get("context_background");
    if (contextBackground == null) {
        return;
    }

    for (Object key : contextBackground.keySet()) {
        String background = (String) contextBackground.get(key);
        this.context_background.add(
            new Tuple<Formula, FormulaString>(
                parseFormula((String) key),
                parseFormulaString(background)
            )
        );
    }
}

private void loadContextUtilities(JSONObject model) {
    JSONObject contextUtilities = (JSONObject) model.get("context_utilities");
    if (contextUtilities == null) {
        return;
    }

    for (Object key : contextUtilities.keySet()) {
        VerifyMap<String, Double> utilitiesForContext =
            new VerifyMap<String, Double>();

        JSONObjecttoVerifyHashDouble(
            (JSONObject) contextUtilities.get(key),
            utilitiesForContext
        );

        this.context_utilities.put(
            parseFormula((String) key),
            utilitiesForContext
        );
    }
}

private void loadContextAffects(JSONObject model) {
    JSONObject contextAffects = (JSONObject) model.get("context_affects");
    if (contextAffects == null) {
        return;
    }

    for (Object contextKey : contextAffects.keySet()) {
        JSONObject affects = (JSONObject) contextAffects.get(contextKey);
        VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext =
            new VerifyMap<String, ArrayList<Tuple<String, String>>>();

        for (Object affectKey : affects.keySet()) {
            affectsForContext.put(
                (String) affectKey,
                parseAffectList((JSONArray) affects.get(affectKey))
            );
        }

        this.context_affects.put(
            parseFormula((String) contextKey),
            affectsForContext
        );
    }
}

private void loadContextGoals(JSONObject model) {
    JSONObject contextGoals = (JSONObject) model.get("context_goals");
    if (contextGoals == null) {
        return;
    }

    for (Object key : contextGoals.keySet()) {
        ArrayList<String> goals = new ArrayList<String>();
        JSONArraytoArrayListString((JSONArray) contextGoals.get(key), goals);
        this.context_goals.put(parseFormula((String) key), goals);
    }
}

private ArrayList<Tuple<String, String>> parseAffectList(JSONArray values) {
    ArrayList<Tuple<String, String>> result =
        new ArrayList<Tuple<String, String>>();

    for (Object value : values) {
        JSONArray tuple = (JSONArray) value;
        result.add(
            new Tuple<String, String>(
                (String) tuple.get(0),
                (String) tuple.get(1)
            )
        );
    }

    return result;
}

private Formula parseFormula(String value) {
    return (Formula) new FormulaString("tmp").fromString(value);
}

private FormulaString parseFormulaString(String value) {
    return (FormulaString) new FormulaString("tmp").fromString(value);
}

private void loadOptional(JSONObject model, ModelSectionLoader loader) {
    try {
        loader.load(model);
    } catch (Exception ignored) {
        // Optional sections may be absent or malformed.
    }
}

@FunctionalInterface
private interface ModelSectionLoader {
    void load(JSONObject model) throws Exception;
}