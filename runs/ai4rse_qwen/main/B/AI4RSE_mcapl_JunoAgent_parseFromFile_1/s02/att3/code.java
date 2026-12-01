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
private interface ParserFunction {
    void parse(JSONObject model) throws Exception;
}

private void parseOptionalSection(JSONObject model, String fieldName, ParserFunction parser) {
    try {
        parser.parse(model);
    } catch (Exception e) {
        // Silent fail - optional field
    }
}

private void parseUtilities(JSONObject model) throws Exception {
    JSONObject utilities = (JSONObject) model.get("utilities");
    if (utilities != null) {
        JSONObjecttoHashDouble(utilities, this.utilities);
        default_utilities = this.utilities;
    }
}

private void parsePatients(JSONObject model) throws Exception {
    JSONArray patients = (JSONArray) model.get("patients");
    if (patients != null) {
        JSONArraytoArrayListString(patients, this.patients);
    }
}

private void parseConsequences(JSONObject model) throws Exception {
    JSONArray consequences = (JSONArray) model.get("consequences");
    if (consequences != null) {
        JSONArraytoArrayListString(consequences, this.consequences);
    }
}

private void parseMechanisms(JSONObject model) throws Exception {
    JSONObject mechanisms = (JSONObject) model.get("mechanisms");
    if (mechanisms != null) {
        for (Object key : mechanisms.keySet()) {
            String value = (String) mechanisms.get(key);
            this.mechanisms.put((String) key, createFormulaFromString(value));
        }
    }
}

private void parseGoalbase(JSONObject model) throws Exception {
    JSONArray goalbase = (JSONArray) model.get("goalbase");
    if (goalbase != null) {
        JSONArraytoArrayListString(goalbase, this.goalbase);
        default_goals = this.goalbase;
    }
}

private void parseAffects(JSONObject model) throws Exception {
    JSONObject affects = (JSONObject) model.get("affects");
    if (affects != null) {
        parseAffectsMap(affects, this.affects);
        default_affects = this.affects;
    }
}

private void parseContextBackground(JSONObject model) throws Exception {
    JSONObject contextBackground = (JSONObject) model.get("context_background");
    if (contextBackground != null) {
        for (Object key : contextBackground.keySet()) {
            String value = (String) contextBackground.get(key);
            Formula contextFormula = createFormulaFromString((String) key);
            FormulaString valueFormula = createFormulaFromString(value);
            this.context_background.add(new Tuple<>(contextFormula, valueFormula));
        }
    }
}

private void parseContextUtilities(JSONObject model) throws Exception {
    JSONObject contextUtilities = (JSONObject) model.get("context_utilities");
    if (contextUtilities != null) {
        for (Object key : contextUtilities.keySet()) {
            VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
            JSONObject utilitiesObj = (JSONObject) contextUtilities.get(key);
            JSONObjecttoVerifyHashDouble(utilitiesObj, utilitiesForContext);
            Formula contextFormula = createFormulaFromString((String) key);
            this.context_utilities.put(contextFormula, utilitiesForContext);
        }
    }
}

private void parseContextAffects(JSONObject model) throws Exception {
    JSONObject contextAffects = (JSONObject) model.get("context_affects");
    if (contextAffects != null) {
        for (Object key : contextAffects.keySet()) {
            VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
            JSONObject affectsObj = (JSONObject) contextAffects.get(key);
            parseAffectsMap(affectsObj, affectsForContext);
            Formula contextFormula = createFormulaFromString((String) key);
            this.context_affects.put(contextFormula, affectsForContext);
        }
    }
}

private void parseContextGoals(JSONObject model) throws Exception {
    JSONObject contextGoals = (JSONObject) model.get("context_goals");
    if (contextGoals != null) {
        for (Object key : contextGoals.keySet()) {
            JSONArray goalsArray = (JSONArray) contextGoals.get(key);
            ArrayList<String> goalsList = new ArrayList<>();
            JSONArraytoArrayListString(goalsArray, goalsList);
            Formula contextFormula = createFormulaFromString((String) key);
            this.context_goals.put(contextFormula, goalsList);
        }
    }
}

private Formula createFormulaFromString(String formulaStr) {
    return (Formula) new FormulaString("tmp").fromString(formulaStr);
}

private void parseAffectsMap(JSONObject affectsObj, Map<String, ArrayList<Tuple<String, String>>> targetMap) throws Exception {
    for (Object key : affectsObj.keySet()) {
        JSONArray list = (JSONArray) affectsObj.get(key);
        ArrayList<Tuple<String, String>> tupleList = new ArrayList<>();
        for (Object item : list) {
            JSONArray tupleArray = (JSONArray) item;
            Tuple<String, String> tuple = new Tuple<>(
                (String) tupleArray.get(0), 
                (String) tupleArray.get(1)
            );
            tupleList.add(tuple);
        }
        targetMap.put((String) key, tupleList);
    }
}