public Term apply(Term args) {
    int lightCount = args.getIntValue();
    validateLightCount(lightCount);

    Random random = new Random();
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> transitions = new ArrayList<>();

    for (List<Term> values : new ComboIterator<>(createChoices(lightCount))) {
        SetTerm state = createState(values);
        generateTransitions(state, lightCount, random, actions, transitions);
    }

    logSummary(transitions, actions);
    return createResult(transitions, actions);
}

private void validateLightCount(int lightCount) {
    if (lightCount < 1) {
        throw new IllegalArgumentException("Light count must be positive");
    }
}

private List<List<Term>> createChoices(int lightCount) {
    List<Term> booleanValues = new ArrayList<>(2);
    booleanValues.add(Term.sym("true"));
    booleanValues.add(Term.sym("false"));

    return new ArrayList<>(
            java.util.Collections.nCopies(lightCount, booleanValues));
}

private SetTerm createState(List<Term> values) {
    Set<Term> state = new LinkedHashSet<>();
    Term trueValue = Term.sym("true");

    for (int index = 0; index < values.size(); index++) {
        state.add(Term.keyVal(
                createLightVariable(index + 1),
                Term.bool(trueValue.equals(values.get(index)))));
    }

    return Term.set(state);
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

        for (int index = 0; index < transitionCount; index++) {
            addTransition(
                    state,
                    selectChangedLights(lightCount, random),
                    lightCount,
                    random,
                    actions,
                    transitions);
        }
    } finally {
        endStateLog();
    }
}

private Set<Integer> selectChangedLights(int lightCount, Random random) {
    int changeCount = random.nextInt(Math.min(2, lightCount)) + 1;
    Set<Integer> changedLights = new LinkedHashSet<>();

    do {
        changedLights.add(random.nextInt(lightCount) + 1);
    } while (changedLights.size() < changeCount);

    return changedLights;
}

private void addTransition(
        SetTerm state,
        Set<Integer> changedLights,
        int lightCount,
        Random random,
        Set<Term> actions,
        List<Term> transitions) {

    Set<Term> nextState = createNextState(
            state,
            changedLights,
            lightCount);

    Term action = createAction(lightCount, random);
    actions.add(action);
    transitions.add(Term.keyVal(
            Term.tuple(action, state),
            Term.set(nextState)));

    logTransition(action, nextState);
}

private Set<Term> createNextState(
        SetTerm state,
        Set<Integer> changedLights,
        int lightCount) {

    Set<Term> nextState = new LinkedHashSet<>();

    for (int index = 1; index <= lightCount; index++) {
        Term variable = createLightVariable(index);
        boolean currentValue = state.get(variable).getBooleanValue();
        boolean nextValue = currentValue ^ changedLights.contains(index);

        nextState.add(Term.keyVal(variable, Term.bool(nextValue)));
    }

    return nextState;
}

private Term createLightVariable(int index) {
    return Term.tuple(
            Term.sym("light"),
            Term.integer(index));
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

private void endStateLog() {
    runWhenVerbose(Logger::decDepth);
}

private void logTransition(Term action, Set<Term> nextState) {
    runWhenVerbose(() -> {
        Logger.msg(name, "Action: " + action);
        Logger.msg(name, "Next state: " + nextState);
    });
}

private void logSummary(List<Term> transitions, Set<Term> actions) {
    runWhenVerbose(() -> {
        Logger.msg(name, "Transitions: " + transitions.size());
        Logger.msg(name, "Actions: " + actions.size());
    });
}

private void runWhenVerbose(Runnable operation) {
    if (verbose) {
        operation.run();
    }
}