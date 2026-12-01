public void parseFromFile(String file) {
    String filename = MCAPLcontroller.getFilename(file);

    try (FileReader reader = new FileReader(filename)) {
        JSONObject model = (JSONObject) new JSONParser().parse(reader);

        JSONArraytoArrayListString((JSONArray) model.get("actions"), actions);
        parseOptional(model.get("utilities"), this::parseUtilities);
        parseOptional(model.get("patients"), this::parsePatients);
        parseOptional(model.get("consequences"), this::parseConsequences);
        parseOptional(model.get("mechanisms"), this::parseMechanisms);
        parseOptional(model.get("goalbase"), this::parseGoals);
        parseOptional(model.get("affects"), this::parseAffects);
        parseOptional(model.get("context_background"), this::parseContextBackground);
        parseOptional(model.get("context_utilities"), this::parseContextUtilities);
        parseOptional(model.get("context_affects"), this::parseContextAffects);
        parseOptional(model.get("context_goals"), this::parseContextGoals);
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void parseUtilities(Object value) {
    JSONObjecttoHashDouble((JSONObject) value, utilities);
    default_utilities = utilities;
}

private void parsePatients(Object value) {
    withObject(value, array ->
            JSONArraytoArrayListString((JSONArray) array, patients));
}

private void parseConsequences(Object value) {
    JSONArraytoArrayListString((JSONArray) value, consequences);
}

private void parseMechanisms(Object value) {
    withObject(value, values ->
            values.forEach((key, formula) ->
                    mechanisms.put((String) key, parseFormula((String) formula))));
}

private void parseGoals(Object value) {
    JSONArraytoArrayListString((JSONArray) value, goalbase);
    default_goals = goalbase;
}

private void parseAffects(Object value) {
    withObject(value, values -> populateAffects(values, affects));
    default_affects = affects;
}

private void parseContextBackground(Object value) {
    withObject(value, values ->
            values.forEach((context, formula) ->
                    context_background.add(new Tuple<>(
                            parseFormula((String) context),
                            parseFormulaString((String) formula)))));
}

private void parseContextUtilities(Object value) {
    withObject(value, values ->
            values.forEach((context, contextValues) -> {
                VerifyMap<String, Double> parsedValues = new VerifyMap<>();
                JSONObjecttoVerifyHashDouble(
                        (JSONObject) contextValues,
                        parsedValues);
                context_utilities.put(
                        parseFormula((String) context),
                        parsedValues);
            }));
}

private void parseContextAffects(Object value) {
    withObject(value, values ->
            values.forEach((context, contextValues) -> {
                VerifyMap<String, ArrayList<Tuple<String, String>>> parsedValues =
                        new VerifyMap<>();
                populateAffects((JSONObject) contextValues, parsedValues);
                context_affects.put(
                        parseFormula((String) context),
                        parsedValues);
            }));
}

private void parseContextGoals(Object value) {
    withObject(value, values ->
            values.forEach((context, contextValues) -> {
                ArrayList<String> parsedGoals = new ArrayList<>();
                JSONArraytoArrayListString(
                        (JSONArray) contextValues,
                        parsedGoals);
                context_goals.put(
                        parseFormula((String) context),
                        parsedGoals);
            }));
}

private void populateAffects(
        JSONObject source,
        Map<String, ArrayList<Tuple<String, String>>> destination) {
    source.forEach((key, values) ->
            destination.put(
                    (String) key,
                    parseAffectList((JSONArray) values)));
}

private ArrayList<Tuple<String, String>> parseAffectList(JSONArray values) {
    ArrayList<Tuple<String, String>> result = new ArrayList<>();

    values.forEach(value -> {
        JSONArray tuple = (JSONArray) value;
        result.add(new Tuple<>(
                (String) tuple.get(0),
                (String) tuple.get(1)));
    });

    return result;
}

private Formula parseFormula(String value) {
    return (Formula) new FormulaString("tmp").fromString(value);
}

private FormulaString parseFormulaString(String value) {
    return (FormulaString) new FormulaString("tmp").fromString(value);
}

private void parseOptional(
        Object value,
        java.util.function.Consumer<Object> parser) {
    try {
        parser.accept(value);
    } catch (Exception ignored) {
        // Optional malformed or missing sections retain their existing values.
    }
}

private void withObject(
        Object value,
        java.util.function.Consumer<JSONObject> parser) {
    if (value != null) {
        parser.accept((JSONObject) value);
    }
}