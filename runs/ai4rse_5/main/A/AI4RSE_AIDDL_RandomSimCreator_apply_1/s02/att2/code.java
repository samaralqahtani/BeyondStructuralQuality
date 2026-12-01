public Term apply(Term args) {
    int lightCount = args.getIntValue();
    if (lightCount < 1) {
        throw new IllegalArgumentException("Light count must be positive");
    }

    Random random = new Random();
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> transitions = new ArrayList<>();

    for (List<Term> values : createStateCombinations(lightCount)) {
        processState(
                createState(values),
                lightCount,
                random,
                actions,
                transitions);
    }

    logMessages(
            "Transitions: " + transitions.size(),
            "Actions: " + actions.size());

    return createResult(transitions, actions);
}

private Iterable<List<Term>> createStateCombinations(int lightCount) {
    List<Term> booleanValues = Arrays.asList(
            Term.sym("true"),
            Term.sym("false"));

    List<List<Term>> choices = new ArrayList<>(
            Collections.nCopies(lightCount, booleanValues));

    return new ComboIterator<>(choices);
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

private void processState(
        SetTerm state,
        int lightCount,
        Random random,
        Set<Term> actions,
        List<Term> transitions) {

    if (!verbose) {
        generateTransitions(state, lightCount, random, actions, transitions);
        return;
    }

    Logger.msg(name, "State: " + state);
    Logger.incDepth();
    try {
        generateTransitions(state, lightCount, random, actions, transitions);
    } finally {
        Logger.decDepth();
    }
}

private void generateTransitions(
        SetTerm state,
        int lightCount,
        Random random,
        Set<Term> actions,
        List<Term> transitions) {

    int transitionCount = random.nextInt(3) + 1;

    for (int index = 0; index < transitionCount; index++) {
        Set<Integer> changedLights = selectChangedLights(lightCount, random);
        Set<Term> nextState = createNextState(
                state,
                lightCount,
                changedLights);

        Term action = Term.tuple(
                Term.sym("push"),
                Term.integer(random.nextInt(lightCount) + 1));

        actions.add(action);
        transitions.add(Term.keyVal(
                Term.tuple(action, state),
                Term.set(nextState)));

        logMessages(
                "Action: " + action,
                "Next state: " + nextState);
    }
}

private Set<Integer> selectChangedLights(
        int lightCount,
        Random random) {

    List<Integer> lightIndexes = new ArrayList<>(lightCount);
    for (int index = 1; index <= lightCount; index++) {
        lightIndexes.add(index);
    }

    Collections.shuffle(lightIndexes, random);

    int changeCount = random.nextInt(Math.min(2, lightCount)) + 1;
    return new HashSet<>(lightIndexes.subList(0, changeCount));
}

private Set<Term> createNextState(
        SetTerm state,
        int lightCount,
        Set<Integer> changedLights) {

    Set<Term> nextState = new LinkedHashSet<>();

    for (int index = 1; index <= lightCount; index++) {
        Term variable = createLightVariable(index);
        Term currentValue = state.get(variable);
        Term nextValue = changedLights.contains(index)
                ? Term.bool(!currentValue.getBooleanValue())
                : currentValue;

        nextState.add(Term.keyVal(variable, nextValue));
    }

    return nextState;
}

private Term createLightVariable(int index) {
    return Term.tuple(
            Term.sym("light"),
            Term.integer(index));
}

private void logMessages(String... messages) {
    if (!verbose) {
        return;
    }

    for (String message : messages) {
        Logger.msg(name, message);
    }
}

private Term createResult(
        List<Term> transitions,
        Set<Term> actions) {

    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(transitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}