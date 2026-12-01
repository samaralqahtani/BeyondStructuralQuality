public Term apply(Term args) {
    int lightCount = args.getIntValue();
    if (lightCount <= 0) {
        throw new IllegalArgumentException("Number of lights must be positive");
    }

    Random random = new Random();
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> stateTransitions = new ArrayList<>();

    for (List<Term> combination : new ComboIterator<>(createStateChoices(lightCount))) {
        SetTerm state = createState(combination);
        generateTransitions(state, lightCount, random, actions, stateTransitions);
    }

    if (verbose) {
        Logger.msg(name, "Transitions: " + stateTransitions.size());
        Logger.msg(name, "Actions: " + actions.size());
    }

    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}

private List<List<Term>> createStateChoices(int lightCount) {
    List<List<Term>> choices = new ArrayList<>(lightCount);

    for (int i = 0; i < lightCount; i++) {
        List<Term> values = new ArrayList<>(2);
        values.add(Term.sym("true"));
        values.add(Term.sym("false"));
        choices.add(values);
    }

    return choices;
}

private SetTerm createState(List<Term> combination) {
    Set<Term> values = new LinkedHashSet<>();
    Term trueValue = Term.sym("true");

    for (int i = 0; i < combination.size(); i++) {
        Term variable = createLightVariable(i + 1);
        boolean value = combination.get(i).equals(trueValue);
        values.add(Term.keyVal(variable, Term.bool(value)));
    }

    return Term.set(values);
}

private void generateTransitions(
        SetTerm state,
        int lightCount,
        Random random,
        Set<Term> actions,
        List<Term> stateTransitions) {

    logState(state);

    try {
        int transitionCount = random.nextInt(3) + 1;

        for (int i = 0; i < transitionCount; i++) {
            Set<Integer> changedLights = selectChangedLights(lightCount, random);
            Set<Term> nextState = createNextState(state, lightCount, changedLights);
            Term action = createAction(lightCount, random);

            actions.add(action);
            stateTransitions.add(
                    Term.keyVal(
                            Term.tuple(action, state),
                            Term.set(nextState)));

            logTransition(action, nextState);
        }
    } finally {
        if (verbose) {
            Logger.decDepth();
        }
    }
}

private Set<Integer> selectChangedLights(int lightCount, Random random) {
    int changeCount = Math.min(random.nextInt(2) + 1, lightCount);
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