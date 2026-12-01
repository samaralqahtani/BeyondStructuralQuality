public Term apply(Term args) {
    int lightCount = args.getIntValue();
    Random random = new Random();
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> transitions = new ArrayList<>();

    for (List<Term> values : new ComboIterator<>(createStateChoices(lightCount))) {
        SetTerm state = createState(values);
        generateTransitions(state, lightCount, random, actions, transitions);
    }

    logSummary(transitions.size(), actions.size());
    return createResult(transitions, actions);
}

private List<List<Term>> createStateChoices(int lightCount) {
    List<Term> booleanValues = java.util.Arrays.asList(
            Term.sym("true"),
            Term.sym("false"));

    return new ArrayList<>(
            java.util.Collections.nCopies(lightCount, booleanValues));
}

private SetTerm createState(List<Term> values) {
    Term trueValue = Term.sym("true");

    return Term.set(createLightState(
            values.size(),
            index -> Term.bool(values.get(index - 1).equals(trueValue))));
}

private void generateTransitions(
        SetTerm state,
        int lightCount,
        Random random,
        Set<Term> actions,
        List<Term> transitions) {

    logState(state);

    try {
        int transitionCount = random.nextInt(3) + 1;

        for (int i = 0; i < transitionCount; i++) {
            boolean[] toggledLights = selectToggledLights(lightCount, random);
            Set<Term> nextState = createNextState(
                    state,
                    lightCount,
                    toggledLights);
            Term action = createAction(lightCount, random);

            actions.add(action);
            transitions.add(Term.keyVal(
                    Term.tuple(action, state),
                    Term.set(nextState)));

            logTransition(action, nextState);
        }
    } finally {
        runWhenVerbose(Logger::decDepth);
    }
}

private boolean[] selectToggledLights(int lightCount, Random random) {
    boolean[] toggled = new boolean[lightCount + 1];
    int changeCount = Math.min(random.nextInt(2) + 1, lightCount);
    int first = random.nextInt(lightCount) + 1;

    toggled[first] = true;

    if (changeCount == 2) {
        int offset = random.nextInt(lightCount - 1) + 1;
        int second = ((first - 1 + offset) % lightCount) + 1;
        toggled[second] = true;
    }

    return toggled;
}

private Set<Term> createNextState(
        SetTerm state,
        int lightCount,
        boolean[] toggledLights) {

    return createLightState(
            lightCount,
            index -> Term.bool(
                    state.get(createLightVariable(index)).getBooleanValue()
                            ^ toggledLights[index]));
}

private Set<Term> createLightState(
        int lightCount,
        java.util.function.IntFunction<Term> valueProvider) {

    Set<Term> state = new LinkedHashSet<>();

    for (int index = 1; index <= lightCount; index++) {
        state.add(Term.keyVal(
                createLightVariable(index),
                valueProvider.apply(index)));
    }

    return state;
}

private Term createLightVariable(int index) {
    return Term.tuple(Term.sym("light"), Term.integer(index));
}

private Term createAction(int lightCount, Random random) {
    return Term.tuple(
            Term.sym("push"),
            Term.integer(random.nextInt(lightCount) + 1));
}

private Term createResult(List<Term> transitions, Set<Term> actions) {
    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(transitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}

private void logState(SetTerm state) {
    runWhenVerbose(() -> {
        Logger.msg(name, "State: " + state);
        Logger.incDepth();
    });
}

private void logTransition(Term action, Set<Term> nextState) {
    runWhenVerbose(() -> {
        Logger.msg(name, "Action: " + action);
        Logger.msg(name, "Next state: " + nextState);
    });
}

private void logSummary(int transitionCount, int actionCount) {
    runWhenVerbose(() -> {
        Logger.msg(name, "Transitions: " + transitionCount);
        Logger.msg(name, "Actions: " + actionCount);
    });
}

private void runWhenVerbose(Runnable operation) {
    if (verbose) {
        operation.run();
    }
}