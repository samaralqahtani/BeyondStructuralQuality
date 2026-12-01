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
        parseOptionalSection(model, "utilities", this::parseUtilities);
        parseOptionalSection(model, "patients", this::parsePatients);
        parseOptionalSection(model, "consequences", this::parseConsequences);
        parseOptionalSection(model, "mechanisms", this::parseMechanisms);
        parseOptionalSection(model, "goalbase", this::parseGoalbase);
        parseOptionalSection(model, "affects", this::parseAffects);
        parseOptionalSection(model, "context_background", this::parseContextBackground);
        parseOptionalSection(model, "context_utilities", this::parseContextUtilities);
        parseOptionalSection(model, "context_affects", this::parseContextAffects);
        parseOptionalSection(model, "context_goals", this::parseContextGoals);
        
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

@FunctionalInterface
private interface JSONObjectConsumer {
    void accept(JSONObject jsonObject) throws Exception;
}

private void parseOptionalSection(JSONObject model, String key, JSONObjectConsumer parser) {
    try {
        Object section = model.get(key);
        if (section != null) {
            parser.accept((JSONObject) section);
        }
    } catch (Exception e) {
        // Silent fail for optional field
    }
}

private void parseUtilities(JSONObject utilities) throws Exception {
    JSONObjecttoHashDouble(utilities, this.utilities);
    default_utilities = this.utilities;
}

private void parsePatients(JSONObject patients) throws Exception {
    JSONArray patientArray = (JSONArray) patients.get("patients");
    if (patientArray != null) {
        JSONArraytoArrayListString(patientArray, this.patients);
    }
}

private void parseConsequences(JSONObject consequences) throws Exception {
    JSONArray consequenceArray = (JSONArray) consequences.get("consequences");
    JSONArraytoArrayListString(consequenceArray, this.consequences);
}

private void parseMechanisms(JSONObject mechanisms) throws Exception {
    for (Object key : mechanisms.keySet()) {
        String value = (String) mechanisms.get(key);
        this.mechanisms.put((String) key, createFormulaFromString(value));
    }
}

private void parseGoalbase(JSONObject goalbase) throws Exception {
    JSONArray goalbaseArray = (JSONArray) goalbase.get("goalbase");
    JSONArraytoArrayListString(goalbaseArray, this.goalbase);
    default_goals = this.goalbase;
}

private void parseAffects(JSONObject affects) throws Exception {
    parseAffectsMap(affects, this.affects);
    default_affects = this.affects;
}

private void parseContextBackground(JSONObject contextBackground) throws Exception {
    for (Object key : contextBackground.keySet()) {
        String value = (String) contextBackground.get(key);
        this.context_background.add(new Tuple<>(
            createFormulaFromString((String) key),
            (FormulaString) createFormulaFromString(value)
        ));
    }
}

private void parseContextUtilities(JSONObject contextUtilities) throws Exception {
    for (Object key : contextUtilities.keySet()) {
        VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
        JSONObjecttoVerifyHashDouble((JSONObject) contextUtilities.get(key), utilitiesForContext);
        this.context_utilities.put(createFormulaFromString((String) key), utilitiesForContext);
    }
}

private void parseContextAffects(JSONObject contextAffects) throws Exception {
    for (Object key : contextAffects.keySet()) {
        VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
        JSONObject affs = (JSONObject) contextAffects.get(key);
        parseAffectsMap(affs, affectsForContext);
        this.context_affects.put(createFormulaFromString((String) key), affectsForContext);
    }
}

private void parseContextGoals(JSONObject contextGoals) throws Exception {
    for (Object key : contextGoals.keySet()) {
        JSONArray value = (JSONArray) contextGoals.get(key);
        ArrayList<String> goals = new ArrayList<>();
        JSONArraytoArrayListString(value, goals);
        this.context_goals.put(createFormulaFromString((String) key), goals);
    }
}

// Helper methods to reduce duplication
private Formula createFormulaFromString(String formulaStr) {
    return (Formula) new FormulaString("tmp").fromString(formulaStr);
}

private void parseAffectsMap(JSONObject affectsObj, Map<String, ArrayList<Tuple<String, String>>> targetMap) {
    for (Object key : affectsObj.keySet()) {
        JSONArray list = (JSONArray) affectsObj.get(key);
        ArrayList<Tuple<String, String>> arrayList = new ArrayList<>();
        for (Object item : list) {
            JSONArray tuple = (JSONArray) item;
            Tuple<String, String> newTuple = new Tuple<>((String) tuple.get(0), (String) tuple.get(1));
            arrayList.add(newTuple);
        }
        targetMap.put((String) key, arrayList);
    }
}