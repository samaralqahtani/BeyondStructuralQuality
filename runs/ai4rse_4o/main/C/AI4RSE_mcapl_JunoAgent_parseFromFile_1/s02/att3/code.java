public void parseFromFile(String file) {
    JSONParser parser = new JSONParser();
    try {
        String absFilename = MCAPLcontroller.getFilename(file);
        JSONObject model = (JSONObject) parser.parse(new FileReader(absFilename));

        parseActions(model);
        parseOptionalEntries(model);
        parseContextSpecificEntries(model);

    } catch (Exception e) {
        System.err.println(e.getMessage());
    }
}

private void parseActions(JSONObject model) {
    JSONArray actions = (JSONArray) model.get("actions");
    JSONArraytoArrayListString(actions, this.actions);
}

private void parseOptionalEntries(JSONObject model) {
    parseUtilities(model);
    parseJSONArrayToList(model, "patients", this.patients);
    parseJSONArrayToList(model, "consequences", this.consequences);
    parseMechanisms(model);
    parseGoalBase(model);
    parseAffects(model);
}

private void parseUtilities(JSONObject model) {
    try {
        JSONObject utilities = (JSONObject) model.get("utilities");
        if (utilities != null) {
            JSONObjecttoHashDouble(utilities, this.utilities);
            default_utilities = this.utilities;
        }
    } catch (Exception ignored) {
    }
}

private void parseJSONArrayToList(JSONObject model, String key, ArrayList<String> list) {
    try {
        JSONArray jsonArray = (JSONArray) model.get(key);
        if (jsonArray != null) {
            JSONArraytoArrayListString(jsonArray, list);
        }
    } catch (Exception ignored) {
    }
}

private void parseMechanisms(JSONObject model) {
    try {
        JSONObject mechanisms = (JSONObject) model.get("mechanisms");
        if (mechanisms != null) {
            for (Object key : mechanisms.keySet()) {
                String value = (String) mechanisms.get(key);
                this.mechanisms.put((String) key, new FormulaString("tmp").fromString(value));
            }
        }
    } catch (Exception ignored) {
    }
}

private void parseGoalBase(JSONObject model) {
    try {
        JSONArray goalbase = (JSONArray) model.get("goalbase");
        if (goalbase != null) {
            JSONArraytoArrayListString(goalbase, this.goalbase);
            default_goals = this.goalbase;
        }
    } catch (Exception ignored) {
    }
}

private void parseAffects(JSONObject model) {
    try {
        JSONObject affects = (JSONObject) model.get("affects");
        if (affects != null) {
            for (Object key : affects.keySet()) {
                JSONArray list = (JSONArray) affects.get(key);
                ArrayList<Tuple<String, String>> tuples = parseTuples(list);
                this.affects.put((String) key, tuples);
            }
        }
        default_affects = this.affects;
    } catch (Exception ignored) {
    }
}

private ArrayList<Tuple<String, String>> parseTuples(JSONArray list) {
    ArrayList<Tuple<String, String>> tuples = new ArrayList<>();
    if (list != null) {
        for (Object item : list) {
            JSONArray tuple = (JSONArray) item;
            tuples.add(new Tuple<>((String) tuple.get(0), (String) tuple.get(1)));
        }
    }
    return tuples;
}

private void parseContextSpecificEntries(JSONObject model) {
    parseContextBackground(model);
    parseContextUtilities(model);
    parseContextAffects(model);
    parseContextGoals(model);
}

private void parseContextBackground(JSONObject model) {
    try {
        JSONObject contextBackground = (JSONObject) model.get("context_background");
        if (contextBackground != null) {
            for (Object key : contextBackground.keySet()) {
                String value = (String) contextBackground.get(key);
                this.context_background.add(new Tuple<>(
                        (Formula) new FormulaString("tmp").fromString((String) key),
                        (FormulaString) new FormulaString("tmp").fromString(value)
                ));
            }
        }
    } catch (Exception ignored) {
    }
}

private void parseContextUtilities(JSONObject model) {
    try {
        JSONObject contextUtilities = (JSONObject) model.get("context_utilities");
        if (contextUtilities != null) {
            for (Object key : contextUtilities.keySet()) {
                VerifyMap<String, Double> utilitiesForContext = new VerifyMap<>();
                JSONObjecttoVerifyHashDouble((JSONObject) contextUtilities.get(key), utilitiesForContext);
                this.context_utilities.put((Formula) new FormulaString("tmp").fromString((String) key), utilitiesForContext);
            }
        }
    } catch (Exception ignored) {
    }
}

private void parseContextAffects(JSONObject model) {
    try {
        JSONObject contextAffects = (JSONObject) model.get("context_affects");
        if (contextAffects != null) {
            for (Object key : contextAffects.keySet()) {
                VerifyMap<String, ArrayList<Tuple<String, String>>> affectsForContext = new VerifyMap<>();
                JSONObject affects = (JSONObject) contextAffects.get(key);
                for (Object subKey : affects.keySet()) {
                    JSONArray list = (JSONArray) affects.get(subKey);
                    ArrayList<Tuple<String, String>> tuples = parseTuples(list);
                    affectsForContext.put((String) subKey, tuples);
                }
                this.context_affects.put((Formula) new FormulaString("tmp").fromString((String) key), affectsForContext);
            }
        }
    } catch (Exception ignored) {
    }
}

private void parseContextGoals(JSONObject model) {
    try {
        JSONObject contextGoals = (JSONObject) model.get("context_goals");
        if (contextGoals != null) {
            for (Object key : contextGoals.keySet()) {
                JSONArray goals = (JSONArray) contextGoals.get(key);
                ArrayList<String> goalList = new ArrayList<>();
                JSONArraytoArrayListString(goals, goalList);
                this.context_goals.put((Formula) new FormulaString("tmp").fromString((String) key), goalList);
            }
        }
    } catch (Exception ignored) {
    }
}