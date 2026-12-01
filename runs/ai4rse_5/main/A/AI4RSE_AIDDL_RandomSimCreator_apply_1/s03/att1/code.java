public Term apply(Term args) {
    int lightCount = args.getIntValue();
    validateLightCount(lightCount);

    Random random = new Random();
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> stateTransitions = new ArrayList<>();

    for (List<Term> combination : createStateCombinations(lightCount)) {
        SetTerm state = createState(combination);
        generateTransitions(state, lightCount, random, actions, stateTransitions);
    }

    logSummary(stateTransitions, actions);
    return createResult(stateTransitions, actions);
}

private void validateLightCount(int lightCount) {
    if (lightCount <= 0) {
        throw new IllegalArgumentException("The number of lights must be greater than zero.");
    }
}

private ComboIterator<Term> createStateCombinations(int lightCount) {
    List<List<Term>> choices = new ArrayList<>(lightCount);
    Term trueValue = Term.sym("true");
    Term falseValue = Term.sym("false");

    for (int i = 0; i < lightCount; i++) {
        choices.add(Arrays.asList(trueValue, falseValue));
    }

    return new ComboIterator<>(choices);
}

private SetTerm createState(List<Term> combination) {
    Set<Term> stateValues = new LinkedHashSet<>();
    Term trueValue = Term.sym("true");

    for (int i = 0; i < combination.size(); i++) {
        stateValues.add(Term.keyVal(
                createLightVariable(i + 1),
                Term.bool(combination.get(i).equals(trueValue))));
    }

    return Term.set(stateValues);
}

private void generateTransitions(
        SetTerm state,
        int lightCount,
        Random random,
        Set<Term> actions,
        List<Term> stateTransitions) {

    logState(state);

    try {
        Set<Term> generatedEffects = new LinkedHashSet<>();
        int transitionCount = Math.min(random.nextInt(3) + 1, maximumDistinctTransitions(lightCount));

        while (generatedEffects.size() < transitionCount) {
            Set<Integer> changedLights = selectChangedLights(lightCount, random);
            SetTerm effects = createEffects(state, changedLights);

            if (!generatedEffects.add(effects)) {
                continue;
            }

            Term action = createAction(lightCount, random);
            Set<Term> nextState = createNextState(state, lightCount, changedLights);

            actions.add(action);
            stateTransitions.add(
                    Term.keyVal(Term.tuple(action, state), Term.set(nextState)));

            logTransition(action, nextState);
        }
    } finally {
        if (verbose) {
            Logger.decDepth();
        }
    }
}

private int maximumDistinctTransitions(int lightCount) {
    return lightCount == 1 ? 1 : 3;
}

private Set<Integer> selectChangedLights(int lightCount, Random random) {
    int changeCount = random.nextInt(Math.min(2, lightCount)) + 1;
    Set<Integer> changedLights = new HashSet<>();

    while (changedLights.size() < changeCount) {
        changedLights.add(random.nextInt(lightCount) + 1);
    }

    return changedLights;
}

private SetTerm createEffects(SetTerm state, Set<Integer> changedLights) {
    Set<Term> effects = new LinkedHashSet<>();

    for (Integer light : changedLights) {
        Term variable = createLightVariable(light);
        effects.add(Term.keyVal(variable, toggledValue(state, variable)));
    }

    return Term.set(effects);
}

private Set<Term> createNextState(
        SetTerm state,
        int lightCount,
        Set<Integer> changedLights) {

    Set<Term> nextState = new LinkedHashSet<>();

    for (int i = 1; i <= lightCount; i++) {
        Term variable = createLightVariable(i);
        Term value = changedLights.contains(i)
                ? toggledValue(state, variable)
                : state.get(variable);

        nextState.add(Term.keyVal(variable, value));
    }

    return nextState;
}

private Term toggledValue(SetTerm state, Term variable) {
    return Term.bool(!state.get(variable).getBooleanValue());
}

private Term createLightVariable(int index) {
    return Term.tuple(Term.sym("light"), Term.integer(index));
}

private Term createAction(int lightCount, Random random) {
    return Term.tuple(
            Term.sym("push"),
            Term.integer(random.nextInt(lightCount) + 1));
}

private void logState(SetTerm state) {
    if (verbose) {
        Logger.msg(name, "State: " + state);
        Logger.incDepth();
    }
}

private void logTransition(Term action, Set<Term> nextState) {
    if (verbose) {
        Logger.msg(name, "Action: " + action);
        Logger.msg(name, "Next state: " + nextState);
    }
}

private void logSummary(List<Term> stateTransitions, Set<Term> actions) {
    if (verbose) {
        Logger.msg(name, "Transitions: " + stateTransitions.size());
        Logger.msg(name, "Actions: " + actions.size());
    }
}

private Term createResult(List<Term> stateTransitions, Set<Term> actions) {
    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}