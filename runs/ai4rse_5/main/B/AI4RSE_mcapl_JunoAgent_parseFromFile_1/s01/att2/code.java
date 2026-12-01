public void parseFromFile(String file) {
    String filename = MCAPLcontroller.getFilename(file);

    try (FileReader reader = new FileReader(filename)) {
        JSONObject model = (JSONObject) new JSONParser().parse(reader);

        JSONArraytoArrayListString((JSONArray) model.get("actions"), actions);

        parseOptional(() -> {
            JSONObject values = (JSONObject) model.get("utilities");
            JSONObjecttoHashDouble(values, utilities);
            default_utilities = utilities;
        });

        parseOptional(() ->
                JSONArraytoArrayListString(
                        (JSONArray) model.get("patients"),
                        patients));

        parseOptional(() ->
                JSONArraytoArrayListString(
                        (JSONArray) model.get("consequences"),
                        consequences));

        parseOptional(() -> {
            JSONObject values = (JSONObject) model.get("mechanisms");
            values.forEach((key, value) ->
                    mechanisms.put((String) key, parseFormula(value)));
        });

        parseOptional(() -> {
            JSONArraytoArrayListString(
                    (JSONArray) model.get("goalbase"),
                    goalbase);
            default_goals = goalbase;
        });

        parseOptional(() -> {
            JSONObject values = (JSONObject) model.get("affects");
            java.util.Optional.ofNullable(values)
                    .ifPresent(value -> parseAffects(value, affects));
            default_affects = affects;
        });

        parseOptional(() -> {
            JSONObject values = (JSONObject) model.get("context_background");
            values.forEach((context, value) ->
                    context_background.add(new Tuple<>(
                            parseFormula(context),
                            (FormulaString) parseFormula(value))));
        });

        parseOptional(() -> {
            JSONObject values = (JSONObject) model.get("context_utilities");
            values.forEach((context, value) -> {
                VerifyMap<String, Double> contextValues = new VerifyMap<>();
                JSONObjecttoVerifyHashDouble(
                        (JSONObject) value,
                        contextValues);
                context_utilities.put(
                        parseFormula(context),
                        contextValues);
            });
        });

        parseOptional(() -> {
            JSONObject values = (JSONObject) model.get("context_affects");
            values.forEach((context, value) -> {
                VerifyMap<String, ArrayList<Tuple<String, String>>> contextValues =
                        new VerifyMap<>();
                parseAffects((JSONObject) value, contextValues);
                context_affects.put(
                        parseFormula(context),
                        contextValues);
            });
        });

        parseOptional(() -> {
            JSONObject values = (JSONObject) model.get("context_goals");
            values.forEach((context, value) -> {
                ArrayList<String> contextValues = new ArrayList<>();
                JSONArraytoArrayListString(
                        (JSONArray) value,
                        contextValues);
                context_goals.put(
                        parseFormula(context),
                        contextValues);
            });
        });
    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void parseOptional(Runnable parser) {
    try {
        parser.run();
    } catch (Exception ignored) {
        // Optional missing or malformed sections do not invalidate the model.
    }
}

private void parseAffects(
        JSONObject values,
        Map<String, ArrayList<Tuple<String, String>>> destination) {

    values.forEach((key, value) -> {
        ArrayList<Tuple<String, String>> parsedValues = new ArrayList<>();

        ((JSONArray) value).forEach(rawTuple -> {
            JSONArray tuple = (JSONArray) rawTuple;
            parsedValues.add(new Tuple<>(
                    (String) tuple.get(0),
                    (String) tuple.get(1)));
        });

        destination.put((String) key, parsedValues);
    });
}

private Formula parseFormula(Object value) {
    return (Formula) new FormulaString("tmp").fromString((String) value);
}