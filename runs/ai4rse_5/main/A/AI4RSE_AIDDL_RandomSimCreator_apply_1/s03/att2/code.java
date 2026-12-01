public Term apply(Term args) {
    int lightCount = requirePositiveLightCount(args.getIntValue());
    Random random = new Random();
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> transitions = new ArrayList<>();

    for (List<Term> values : createStateCombinations(lightCount)) {
        SetTerm state = createState(values);
        generateTransitions(state, lightCount, random, actions, transitions);
    }

    logSummary(transitions.size(), actions.size());
    return createResult(transitions, actions);
}

private int requirePositiveLightCount(int lightCount) {
    if (lightCount < 1) {
        throw new IllegalArgumentException("The number of lights must be positive.");
    }
    return lightCount;
}

private Iterable<List<Term>> createStateCombinations(int lightCount) {
    List<Term> booleanValues = new ArrayList<>(2);
    booleanValues.add(Term.sym("true"));
    booleanValues.add(Term.sym("false"));

    List<List<Term>> choices = new ArrayList<>(lightCount);
    for (int i = 0; i < lightCount; i++) {
        choices.add(booleanValues);
    }

    return new ComboIterator<>(choices);
}

private SetTerm createState(List<Term> values) {
    Set<Term> assignments = new LinkedHashSet<>();
    Term trueSymbol = Term.sym("true");

    for (int index = 0; index < values.size(); index++) {
        assignments.add(createAssignment(
                index + 1,
                values.get(index).equals(trueSymbol)));
    }

    return Term.set(assignments);
}

private void generateTransitions(
        SetTerm state,
        int lightCount,
        Random random,
        Set<Term> actions,
        List<Term> transitions) {

    beginStateLog(state);
    try {
        int transitionCount = random.nextInt(maximumTransitionCount(lightCount)) + 1;
        Set<Set<Integer>> generatedChanges = new HashSet<>();

        for (int i = 0; i < transitionCount; i++) {
            Set<Integer> changedLights =
                    selectUniqueChanges(lightCount, random, generatedChanges);

            Term action = createAction(lightCount, random);
            Set<Term> nextState = createNextState(state, lightCount, changedLights);

            actions.add(action);
            transitions.add(Term.keyVal(
                    Term.tuple(action, state),
                    Term.set(nextState)));

            logTransition(action, nextState);
        }
    } finally {
        endStateLog();
    }
}

private int maximumTransitionCount(int lightCount) {
    return lightCount == 1 ? 1 : 3;
}

private Set<Integer> selectUniqueChanges(
        int lightCount,
        Random random,
        Set<Set<Integer>> generatedChanges) {

    Set<Integer> changedLights;
    do {
        changedLights = selectChanges(lightCount, random);
    } while (!generatedChanges.add(changedLights));

    return changedLights;
}

private Set<Integer> selectChanges(int lightCount, Random random) {
    int changeCount = random.nextInt(Math.min(2, lightCount)) + 1;
    Set<Integer> changedLights = new LinkedHashSet<>(changeCount);

    int firstLight = random.nextInt(lightCount) + 1;
    changedLights.add(firstLight);

    if (changeCount == 2) {
        int secondLight = random.nextInt(lightCount - 1) + 1;
        changedLights.add(secondLight >= firstLight ? secondLight + 1 : secondLight);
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
        boolean nextValue = changedLights.contains(index)
                ? !currentValue
                : currentValue;

        nextState.add(Term.keyVal(variable, Term.bool(nextValue)));
    }

    return nextState;
}

private Term createAssignment(int lightIndex, boolean value) {
    return Term.keyVal(createLightVariable(lightIndex), Term.bool(value));
}

private Term createLightVariable(int lightIndex) {
    return Term.tuple(Term.sym("light"), Term.integer(lightIndex));
}

private Term createAction(int lightCount, Random random) {
    return Term.tuple(
            Term.sym("push"),
            Term.integer(random.nextInt(lightCount) + 1));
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

private void logSummary(int transitionCount, int actionCount) {
    if (verbose) {
        Logger.msg(name, "Transitions: " + transitionCount);
        Logger.msg(name, "Actions: " + actionCount);
    }
}

private Term createResult(List<Term> transitions, Set<Term> actions) {
    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(transitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}