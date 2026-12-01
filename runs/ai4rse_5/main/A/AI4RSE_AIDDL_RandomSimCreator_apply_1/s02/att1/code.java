public Term apply(Term args) {
    int lightCount = args.getIntValue();
    Random random = new Random();

    Set<Term> actions = new LinkedHashSet<>();
    List<Term> transitions = new ArrayList<>();

    for (List<Term> combination : createStateCombinations(lightCount)) {
        SetTerm state = createState(combination);
        generateTransitions(state, lightCount, random, actions, transitions);
    }

    logSummary(transitions, actions);
    return createResult(transitions, actions);
}

private Iterable<List<Term>> createStateCombinations(int lightCount) {
    List<List<Term>> choices = new ArrayList<>();
    Term trueTerm = Term.sym("true");
    Term falseTerm = Term.sym("false");

    for (int i = 0; i < lightCount; i++) {
        List<Term> stateChoice = new ArrayList<>();
        stateChoice.add(trueTerm);
        stateChoice.add(falseTerm);
        choices.add(stateChoice);
    }

    return new ComboIterator<>(choices);
}

private SetTerm createState(List<Term> combination) {
    Set<Term> state = new LinkedHashSet<>();
    Term trueTerm = Term.sym("true");

    for (int i = 0; i < combination.size(); i++) {
        state.add(Term.keyVal(
                createLightVariable(i + 1),
                Term.bool(combination.get(i).equals(trueTerm))));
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
        if (lightCount <= 0) {
            return;
        }

        int transitionCount = random.nextInt(3) + 1;
        for (int i = 0; i < transitionCount; i++) {
            addTransition(state, lightCount, random, actions, transitions);
        }
    } finally {
        if (verbose) {
            Logger.decDepth();
        }
    }
}

private void addTransition(
        SetTerm state,
        int lightCount,
        Random random,
        Set<Term> actions,
        List<Term> transitions) {

    Set<Integer> changedLights = selectChangedLights(lightCount, random);
    Set<Term> nextState = createNextState(state, lightCount, changedLights);

    Term actionName = Term.tuple(
            Term.sym("push"),
            Term.integer(random.nextInt(lightCount) + 1));

    actions.add(actionName);
    transitions.add(Term.keyVal(
            Term.tuple(actionName, state),
            Term.set(nextState)));

    logTransition(actionName, nextState);
}

private Set<Integer> selectChangedLights(int lightCount, Random random) {
    int maximumChanges = Math.min(2, lightCount);
    int changeCount = random.nextInt(maximumChanges) + 1;
    Set<Integer> changedLights = new HashSet<>();

    while (changedLights.size() < changeCount) {
        changedLights.add(random.nextInt(lightCount) + 1);
    }

    return changedLights;
}

private Set<Term> createNextState(
        SetTerm state,
        int lightCount,
        Set<Integer> changedLights) {

    Set<Term> nextState = new LinkedHashSet<>();

    for (int i = 1; i <= lightCount; i++) {
        Term variable = createLightVariable(i);
        Term currentValue = state.get(variable);
        Term nextValue = changedLights.contains(i)
                ? Term.bool(!currentValue.getBooleanValue())
                : currentValue;

        nextState.add(Term.keyVal(variable, nextValue));
    }

    return nextState;
}

private Term createLightVariable(int index) {
    return Term.tuple(Term.sym("light"), Term.integer(index));
}

private void logState(SetTerm state) {
    if (!verbose) {
        return;
    }

    Logger.msg(name, "State: " + state);
    Logger.incDepth();
}

private void logTransition(Term actionName, Set<Term> nextState) {
    if (!verbose) {
        return;
    }

    Logger.msg(name, "Action: " + actionName);
    Logger.msg(name, "Next state: " + nextState);
}

private void logSummary(List<Term> transitions, Set<Term> actions) {
    if (!verbose) {
        return;
    }

    Logger.msg(name, "Transitions: " + transitions.size());
    Logger.msg(name, "Actions: " + actions.size());
}

private Term createResult(List<Term> transitions, Set<Term> actions) {
    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(transitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}