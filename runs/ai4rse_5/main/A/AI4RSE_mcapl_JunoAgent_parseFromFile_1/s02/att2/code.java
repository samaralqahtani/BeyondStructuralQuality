public void parseFromFile(String file) {
    try (FileReader reader =
            new FileReader(MCAPLcontroller.getFilename(file))) {
        JSONObject model =
            (JSONObject) new JSONParser().parse(reader);

        JSONArraytoArrayListString(
            (JSONArray) model.get("actions"),
            actions
        );

        parseOptional(() -> withObject(model, "utilities", values -> {
            JSONObjecttoHashDouble(values, utilities);
            default_utilities = utilities;
        }));

        parseOptional(() ->
            withArray(model, "patients",
                values -> JSONArraytoArrayListString(values, patients)));

        parseOptional(() ->
            withArray(model, "consequences",
                values -> JSONArraytoArrayListString(values, consequences)));

        parseOptional(() ->
            withObject(model, "mechanisms", values ->
                forEachEntry(values, (key, value) ->
                    mechanisms.put(key, parseFormula((String) value)))));

        parseOptional(() -> withArray(model, "goalbase", values -> {
            JSONArraytoArrayListString(values, goalbase);
            default_goals = goalbase;
        }));

        parseOptional(() -> {
            withObject(model, "affects", values ->
                forEachEntry(values, (key, value) ->
                    affects.put(key, parseAffectTuples((JSONArray) value))));
            default_affects = affects;
        });

        parseOptional(() ->
            withObject(model, "context_background", values ->
                forEachEntry(values, (context, background) ->
                    context_background.add(
                        new Tuple<Formula, FormulaString>(
                            parseFormula(context),
                            parseFormulaString((String) background)
                        )
                    ))));

        parseOptional(() ->
            withObject(model, "context_utilities", values ->
                forEachEntry(values, (context, value) -> {
                    VerifyMap<String, Double> contextualUtilities =
                        new VerifyMap<String, Double>();

                    JSONObjecttoVerifyHashDouble(
                        (JSONObject) value,
                        contextualUtilities
                    );

                    context_utilities.put(
                        parseFormula(context),
                        contextualUtilities
                    );
                })));

        parseOptional(() ->
            withObject(model, "context_affects", values ->
                forEachEntry(values, (context, value) -> {
                    VerifyMap<String, ArrayList<Tuple<String, String>>>
                        contextualAffects =
                            new VerifyMap<String,
                                ArrayList<Tuple<String, String>>>();

                    forEachEntry((JSONObject) value, (affect, tuples) ->
                        contextualAffects.put(
                            affect,
                            parseAffectTuples((JSONArray) tuples)
                        ));

                    context_affects.put(
                        parseFormula(context),
                        contextualAffects
                    );
                })));

        parseOptional(() ->
            withObject(model, "context_goals", values ->
                forEachEntry(values, (context, value) -> {
                    ArrayList<String> contextualGoals =
                        new ArrayList<String>();

                    JSONArraytoArrayListString(
                        (JSONArray) value,
                        contextualGoals
                    );

                    context_goals.put(
                        parseFormula(context),
                        contextualGoals
                    );
                })));
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void withObject(
        JSONObject model,
        String name,
        JsonObjectConsumer consumer) throws Exception {
    Object value = model.get(name);
    if (value != null) {
        consumer.accept((JSONObject) value);
    }
}

private void withArray(
        JSONObject model,
        String name,
        JsonArrayConsumer consumer) throws Exception {
    Object value = model.get(name);
    if (value != null) {
        consumer.accept((JSONArray) value);
    }
}

private void forEachEntry(
        JSONObject object,
        JsonEntryConsumer consumer) {
    object.forEach((key, value) ->
        consumer.accept((String) key, value));
}

private ArrayList<Tuple<String, String>> parseAffectTuples(
        JSONArray values) {
    ArrayList<Tuple<String, String>> tuples =
        new ArrayList<Tuple<String, String>>();

    values.forEach(value -> {
        JSONArray tuple = (JSONArray) value;
        tuples.add(
            new Tuple<String, String>(
                (String) tuple.get(0),
                (String) tuple.get(1)
            )
        );
    });

    return tuples;
}

private Formula parseFormula(String value) {
    return (Formula) new FormulaString("tmp").fromString(value);
}

private FormulaString parseFormulaString(String value) {
    return (FormulaString) new FormulaString("tmp").fromString(value);
}

private void parseOptional(OptionalSection section) {
    try {
        section.parse();
    } catch (Exception ignored) {
        // A missing or malformed optional section does not invalidate the model.
    }
}

@FunctionalInterface
private interface OptionalSection {
    void parse() throws Exception;
}

@FunctionalInterface
private interface JsonObjectConsumer {
    void accept(JSONObject value) throws Exception;
}

@FunctionalInterface
private interface JsonArrayConsumer {
    void accept(JSONArray value) throws Exception;
}

@FunctionalInterface
private interface JsonEntryConsumer {
    void accept(String key, Object value);
}