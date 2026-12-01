public Term apply(Term args) {
    int lightCount = validateLightCount(args.getIntValue());
    Random random = new Random();
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> transitions = new ArrayList<>();

    for (List<Term> values : createStateCombinations(lightCount)) {
        SetTerm state = createState(values);
        generateTransitions(state, lightCount, random, actions, transitions);
    }

    logSummary(transitions, actions);
    return createResult(transitions, actions);
}

private int validateLightCount(int lightCount) {
    if (lightCount <= 0) {
        throw new IllegalArgumentException("The number of lights must be positive.");
    }
    return lightCount;
}

private Iterable<List<Term>> createStateCombinations(int lightCount) {
    List<Term> booleanValues = new ArrayList<>(2);
    booleanValues.add(Term.sym("true"));
    booleanValues.add(Term.sym("false"));

    List<List<Term>> choices = new ArrayList<>(lightCount);
    for (int index = 0; index < lightCount; index++) {
        choices.add(booleanValues);
    }
    return new ComboIterator<>(choices);
}

private SetTerm createState(List<Term> values) {
    Set<Term> state = new LinkedHashSet<>(values.size());
    Term trueValue = Term.sym("true");

    for (int index = 0; index < values.size(); index++) {
        state.add(createAssignment(index + 1, values.get(index).equals(trueValue)));
    }
    return Term.set(state);
}

private void generateTransitions(
        SetTerm state,
        int lightCount,
        Random random,
        Set<Term> actions,
        List<Term> transitions) {

    beginStateLog(state);
    try {
        int transitionCount = random.nextInt(3) + 1;

        for (int index = 0; index < transitionCount; index++) {
            Set<Integer> changedLights = selectChangedLights(lightCount, random);
            Set<Term> nextState = createNextState(state, lightCount, changedLights);
            Term action = createAction(lightCount, random);

            actions.add(action);
            transitions.add(createTransition(action, state, nextState));
            logTransition(action, nextState);
        }
    } finally {
        endStateLog();
    }
}

private Set<Integer> selectChangedLights(int lightCount, Random random) {
    int changeCount = random.nextInt(Math.min(2, lightCount)) + 1;
    int firstLight = random.nextInt(lightCount) + 1;

    Set<Integer> changedLights = new LinkedHashSet<>(changeCount);
    changedLights.add(firstLight);

    if (changeCount == 2) {
        int offset = random.nextInt(lightCount - 1) + 1;
        changedLights.add(((firstLight - 1 + offset) % lightCount) + 1);
    }
    return changedLights;
}

private Set<Term> createNextState(
        SetTerm state,
        int lightCount,
        Set<Integer> changedLights) {

    Set<Term> nextState = new LinkedHashSet<>(lightCount);

    for (int index = 1; index <= lightCount; index++) {
        Term variable = createLightVariable(index);
        boolean currentValue = state.get(variable).getBooleanValue();
        boolean nextValue = currentValue ^ changedLights.contains(index);
        nextState.add(Term.keyVal(variable, Term.bool(nextValue)));
    }
    return nextState;
}

private Term createTransition(Term action, SetTerm state, Set<Term> nextState) {
    return Term.keyVal(Term.tuple(action, state), Term.set(nextState));
}

private Term createAction(int lightCount, Random random) {
    return Term.tuple(
            Term.sym("push"),
            Term.integer(random.nextInt(lightCount) + 1));
}

private Term createAssignment(int lightIndex, boolean value) {
    return Term.keyVal(createLightVariable(lightIndex), Term.bool(value));
}

private Term createLightVariable(int lightIndex) {
    return Term.tuple(Term.sym("light"), Term.integer(lightIndex));
}

private void beginStateLog(SetTerm state) {
    if (verbose) {
        Logger.msg(name, "State: " + state);
        Logger.incDepth();
    }
}

private void endStateLog() {
    if (verbose) {
        Logger.decDepth();
    }
}

private void logTransition(Term action, Set<Term> nextState) {
    if (verbose) {
        Logger.msg(name, "Action: " + action);
        Logger.msg(name, "Next state: " + nextState);
    }
}

private void logSummary(List<Term> transitions, Set<Term> actions) {
    if (verbose) {
        Logger.msg(name, "Transitions: " + transitions.size());
        Logger.msg(name, "Actions: " + actions.size());
    }
}

private Term createResult(List<Term> transitions, Set<Term> actions) {
    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(transitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}