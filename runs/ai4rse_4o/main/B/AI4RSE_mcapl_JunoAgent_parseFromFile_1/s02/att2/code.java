public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    try {
        String absFilename = MCAPLcontroller.getFilename(file);
        JSONObject model = (JSONObject) parser.parse(new FileReader(absFilename));

        parseActions(model);
        parseOptionalEntries(model);
        parseContextSpecificEntries(model);

    } catch (Exception e) {
        System.err.println("Error parsing file: " + e.getMessage());
    }
}

private void parseActions(JSONObject model) {
    JSONArray actions = (JSONArray) model.get("actions");
    if (actions != null) {
        JSONArraytoArrayListString(actions, this.actions);
    }
}

private void parseOptionalEntries(JSONObject model) {
    parseJSONObject(model, "utilities", this::parseUtilities);
    parseJSONArray(model, "patients", this.patients);
    parseJSONArray(model, "consequences", this.consequences);
    parseJSONObject(model, "mechanisms", this::parseMechanisms);
    parseJSONArray(model, "goalbase", this.goalbase, () -> default_goals = this.goalbase);
    parseJSONObject(model, "affects", this::parseAffects);
}

private void parseContextSpecificEntries(JSONObject model) {
    parseJSONObject(model, "context_background", this::parseContextBackground);
    parseJSONObject(model, "context_utilities", this::parseContextUtilities);
    parseJSONObject(model, "context_affects", this::parseContextAffects);
    parseJSONObject(model, "context_goals", this::parseContextGoals);
}

private void parseUtilities(JSONObject utilities) {
    if (utilities != null) {
        JSONObjecttoHashDouble(utilities, this.utilities);
        default_utilities = this.utilities;
    }
}

private void parseMechanisms(JSONObject mechanisms) {
    if (mechanisms != null) {
        mechanisms.forEach((key, value) -> {
            String formulaString = (String) value;
            this.mechanisms.put((String) key, new FormulaString("tmp").fromString(formulaString));
        });
    }
}

private void parseAffects(JSONObject affects) {
    if (affects != null) {
        affects.forEach((key, value) -> {
            JSONArray list = (JSONArray) value;
            ArrayList<Tuple<String, String>> tuples = new ArrayList<>();
            list.forEach(item -> {
                JSONArray tuple = (JSONArray) item;
                tuples.add(new Tuple<>((String) tuple.get(0), (String) tuple.get(1)));
            });
            this.affects.put((String) key, tuples);
        });
        default_affects = this.affects;
    }
}

private void parseContextBackground(JSONObject contextBackground) {
    if (contextBackground != null) {
        contextBackground.forEach((key, value) -> {
            String formulaString = (String) value;
            this.context_background.add(new Tuple<>(
                    new FormulaString("tmp").fromString((String) key),
                    new FormulaString("tmp").fromString(formulaString)
            ));
        });
    }
}

private void parseContextUtilities(JSONObject contextUtilities) {
    if (contextUtilities != null) {
        contextUtilities.forEach((key, value) -> {
            VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
            JSONObjecttoVerifyHashDouble((JSONObject) value, utilitiesForContext);
            this.context_utilities.put(
                    new FormulaString("tmp").fromString((String) key),
                    utilitiesForContext
            );
        });
    }
}

private void parseContextAffects(JSONObject contextAffects) {
    if (contextAffects != null) {
        contextAffects.forEach((key, value) -> {
            VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
            JSONObject affects = (JSONObject) value;
            affects.forEach((subKey, subValue) -> {
                JSONArray list = (JSONArray) subValue;
                ArrayList<Tuple<String, String>> tuples = new ArrayList<>();
                list.forEach(item -> {
                    JSONArray tuple = (JSONArray) item;
                    tuples.add(new Tuple<>((String) tuple.get(0), (String) tuple.get(1)));
                });
                affectsForContext.put((String) subKey, tuples);
            });
            this.context_affects.put(
                    new FormulaString("tmp").fromString((String) key),
                    affectsForContext
            );
        });
    }
}

private void parseContextGoals(JSONObject contextGoals) {
    if (contextGoals != null) {
        contextGoals.forEach((key, value) -> {
            JSONArray values = (JSONArray) value;
            ArrayList<String> goals = new ArrayList<>();
            JSONArraytoArrayListString(values, goals);
            this.context_goals.put(
                    new FormulaString("tmp").fromString((String) key),
                    goals
            );
        });
    }
}

private void parseJSONArray(JSONObject model, String key, ArrayList<String> target) {
    parseJSONArray(model, key, target, null);
}

private void parseJSONArray(JSONObject model, String key, ArrayList<String> target, Runnable postProcessing) {
    try {
        JSONArray array = (JSONArray) model.get(key);
        if (array != null) {
            JSONArraytoArrayListString(array, target);
            if (postProcessing != null) {
                postProcessing.run();
            }
        }
    } catch (Exception ignored) {
    }
}

private void parseJSONObject(JSONObject model, String key, Consumer<JSONObject> parser) {
    try {
        JSONObject object = (JSONObject) model.get(key);
        if (object != null) {
            parser.accept(object);
        }
    } catch (Exception ignored) {
    }
}