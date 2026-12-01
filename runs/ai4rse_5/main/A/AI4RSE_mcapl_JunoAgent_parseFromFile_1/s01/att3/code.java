public void parseFromFile(String file) {
    try (FileReader reader =
            new FileReader(MCAPLcontroller.getFilename(file))) {
        JSONObject model = (JSONObject) new JSONParser().parse(reader);

        JSONArraytoArrayListString(
            (JSONArray) model.get("actions"),
            this.actions
        );

        loadOptional(model, "utilities", JSONObject.class, this::loadUtilities);
        loadOptional(model, "patients", JSONArray.class, this::loadPatients);
        loadOptional(model, "consequences", JSONArray.class, this::loadConsequences);
        loadOptional(model, "mechanisms", JSONObject.class, this::loadMechanisms);
        loadOptional(model, "goalbase", JSONArray.class, this::loadGoalbase);
        loadOptional(model, "affects", JSONObject.class, this::loadAffects);
        loadOptional(
            model,
            "context_background",
            JSONObject.class,
            this::loadContextBackground
        );
        loadOptional(
            model,
            "context_utilities",
            JSONObject.class,
            this::loadContextUtilities
        );
        loadOptional(
            model,
            "context_affects",
            JSONObject.class,
            this::loadContextAffects
        );
        loadOptional(
            model,
            "context_goals",
            JSONObject.class,
            this::loadContextGoals
        );
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private <T> void loadOptional(
        JSONObject model,
        String key,
        Class<T> type,
        java.util.function.Consumer<T> loader) {
    try {
        loader.accept(type.cast(model.get(key)));
    } catch (Exception ignored) {
        // Optional sections may be absent or malformed.
    }
}

private void loadUtilities(JSONObject source) {
    JSONObjecttoHashDouble(source, this.utilities);
    this.default_utilities = this.utilities;
}

private void loadPatients(JSONArray source) {
    java.util.Optional.ofNullable(source).ifPresent(
        value -> JSONArraytoArrayListString(value, this.patients)
    );
}

private void loadConsequences(JSONArray source) {
    JSONArraytoArrayListString(source, this.consequences);
}

private void loadMechanisms(JSONObject source) {
    source.forEach((key, value) ->
        this.mechanisms.put(
            (String) key,
            parseFormula((String) value)
        )
    );
}

private void loadGoalbase(JSONArray source) {
    JSONArraytoArrayListString(source, this.goalbase);
    this.default_goals = this.goalbase;
}

private void loadAffects(JSONObject source) {
    entriesOf(source).forEach((key, value) ->
        this.affects.put(
            (String) key,
            parseAffects((JSONArray) value)
        )
    );
    this.default_affects = this.affects;
}

private void loadContextBackground(JSONObject source) {
    entriesOf(source).forEach((context, background) ->
        this.context_background.add(
            new Tuple<Formula, FormulaString>(
                parseFormula((String) context),
                parseFormulaString((String) background)
            )
        )
    );
}

private void loadContextUtilities(JSONObject source) {
    entriesOf(source).forEach((context, utilities) ->
        this.context_utilities.put(
            parseFormula((String) context),
            parseUtilities((JSONObject) utilities)
        )
    );
}

private void loadContextAffects(JSONObject source) {
    entriesOf(source).forEach((context, affects) ->
        this.context_affects.put(
            parseFormula((String) context),
            parseContextAffects((JSONObject) affects)
        )
    );
}

private void loadContextGoals(JSONObject source) {
    entriesOf(source).forEach((context, goals) ->
        this.context_goals.put(
            parseFormula((String) context),
            parseStrings((JSONArray) goals)
        )
    );
}

private JSONObject entriesOf(JSONObject source) {
    return source == null ? new JSONObject() : source;
}

private VerifyMap<String, Double> parseUtilities(JSONObject source) {
    VerifyMap<String, Double> result = new VerifyMap<String, Double>();
    JSONObjecttoVerifyHashDouble(source, result);
    return result;
}

private VerifyMap<String, ArrayList<Tuple<String, String>>> parseContextAffects(
        JSONObject source) {
    VerifyMap<String, ArrayList<Tuple<String, String>>> result =
        new VerifyMap<String, ArrayList<Tuple<String, String>>>();

    source.forEach((key, value) ->
        result.put(
            (String) key,
            parseAffects((JSONArray) value)
        )
    );

    return result;
}

private ArrayList<Tuple<String, String>> parseAffects(JSONArray source) {
    ArrayList<Tuple<String, String>> result =
        new ArrayList<Tuple<String, String>>();

    source.forEach(value ->
        result.add(parseAffect((JSONArray) value))
    );

    return result;
}

private Tuple<String, String> parseAffect(JSONArray source) {
    return new Tuple<String, String>(
        (String) source.get(0),
        (String) source.get(1)
    );
}

private ArrayList<String> parseStrings(JSONArray source) {
    ArrayList<String> result = new ArrayList<String>();
    JSONArraytoArrayListString(source, result);
    return result;
}

private Formula parseFormula(String source) {
    return (Formula) new FormulaString("tmp").fromString(source);
}

private FormulaString parseFormulaString(String source) {
    return (FormulaString) new FormulaString("tmp").fromString(source);
}