public void parseFromFile(String file) {
    String absoluteFilename = MCAPLcontroller.getFilename(file);

    try (FileReader reader = new FileReader(absoluteFilename)) {
        JSONObject model = (JSONObject) new JSONParser().parse(reader);

        JSONArraytoArrayListString((JSONArray) model.get("actions"), this.actions);

        loadOptional(model, "utilities", this::loadUtilities);
        loadOptional(model, "patients", this::loadPatients);
        loadOptional(model, "consequences", this::loadConsequences);
        loadOptional(model, "mechanisms", this::loadMechanisms);
        loadOptional(model, "goalbase", this::loadGoalbase);
        loadOptional(model, "affects", this::loadAffects);
        loadOptional(model, "context_background", this::loadContextBackground);
        loadOptional(model, "context_utilities", this::loadContextUtilities);
        loadOptional(model, "context_affects", this::loadContextAffects);
        loadOptional(model, "context_goals", this::loadContextGoals);
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void loadUtilities(Object value) {
    JSONObjecttoHashDouble((JSONObject) value, this.utilities);
    this.default_utilities = this.utilities;
}

private void loadPatients(Object value) {
    copyStringsIfPresent((JSONArray) value, this.patients);
}

private void loadConsequences(Object value) {
    JSONArraytoArrayListString((JSONArray) value, this.consequences);
}

private void loadMechanisms(Object value) {
    forEachEntry(
        (JSONObject) value,
        (name, formula) -> this.mechanisms.put(name, parseFormula((String) formula))
    );
}

private void loadGoalbase(Object value) {
    JSONArraytoArrayListString((JSONArray) value, this.goalbase);
    this.default_goals = this.goalbase;
}

private void loadAffects(Object value) {
    forEachEntry(
        (JSONObject) value,
        (name, affects) -> this.affects.put(name, parseAffects((JSONArray) affects))
    );
    this.default_affects = this.affects;
}

private void loadContextBackground(Object value) {
    forEachEntry(
        (JSONObject) value,
        (context, background) -> this.context_background.add(
            new Tuple<Formula, FormulaString>(
                parseFormula(context),
                parseFormulaString((String) background)
            )
        )
    );
}

private void loadContextUtilities(Object value) {
    forEachEntry(
        (JSONObject) value,
        (context, utilities) -> this.context_utilities.put(
            parseFormula(context),
            parseUtilities((JSONObject) utilities)
        )
    );
}

private void loadContextAffects(Object value) {
    forEachEntry(
        (JSONObject) value,
        (context, affects) -> this.context_affects.put(
            parseFormula(context),
            parseContextAffects((JSONObject) affects)
        )
    );
}

private void loadContextGoals(Object value) {
    forEachEntry(
        (JSONObject) value,
        (context, goals) -> this.context_goals.put(
            parseFormula(context),
            parseStrings((JSONArray) goals)
        )
    );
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

    forEachEntry(
        source,
        (name, affects) -> result.put(name, parseAffects((JSONArray) affects))
    );
    return result;
}

private ArrayList<Tuple<String, String>> parseAffects(JSONArray source) {
    ArrayList<Tuple<String, String>> result =
        new ArrayList<Tuple<String, String>>();

    source.forEach(value -> result.add(parseAffect((JSONArray) value)));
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

private void copyStringsIfPresent(JSONArray source, ArrayList<String> target) {
    if (source != null) {
        JSONArraytoArrayListString(source, target);
    }
}

private Formula parseFormula(String source) {
    return (Formula) new FormulaString("tmp").fromString(source);
}

private FormulaString parseFormulaString(String source) {
    return (FormulaString) new FormulaString("tmp").fromString(source);
}

private void forEachEntry(JSONObject source, JsonEntryConsumer consumer) {
    if (source != null) {
        source.forEach(
            (key, value) -> consumer.accept((String) key, value)
        );
    }
}

private void loadOptional(
        JSONObject model,
        String sectionName,
        SectionLoader loader) {
    try {
        loader.load(model.get(sectionName));
    } catch (Exception ignored) {
        // Optional sections may be absent or malformed.
    }
}

@FunctionalInterface
private interface SectionLoader {
    void load(Object value) throws Exception;
}

@FunctionalInterface
private interface JsonEntryConsumer {
    void accept(String key, Object value);
}