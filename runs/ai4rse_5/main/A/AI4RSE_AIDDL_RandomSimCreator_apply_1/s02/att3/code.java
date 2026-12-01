public Term apply(Term args) {
    int lightCount = args.getIntValue();
    if (lightCount < 1) {
        throw new IllegalArgumentException("Light count must be positive");
    }

    Random random = new Random();
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> transitions = new ArrayList<>();

    generateStates(
            new boolean[lightCount],
            0,
            random,
            actions,
            transitions);

    logSummary(transitions.size(), actions.size());
    return createResult(transitions, actions);
}

private void generateStates(
        boolean[] values,
        int index,
        Random random,
        Set<Term> actions,
        List<Term> transitions) {

    if (index == values.length) {
        processState(createState(values), random, actions, transitions);
        return;
    }

    values[index] = true;
    generateStates(values, index + 1, random, actions, transitions);

    values[index] = false;
    generateStates(values, index + 1, random, actions, transitions);
}

private SetTerm createState(boolean[] values) {
    Set<Term> entries = java.util.stream.IntStream
            .range(0, values.length)
            .mapToObj(index -> Term.keyVal(
                    createLightVariable(index + 1),
                    Term.bool(values[index])))
            .collect(java.util.stream.Collectors.toCollection(
                    LinkedHashSet::new));

    return Term.set(entries);
}

private void processState(
        SetTerm state,
        Random random,
        Set<Term> actions,
        List<Term> transitions) {

    if (!verbose) {
        generateTransitions(state, random, actions, transitions);
        return;
    }

    Logger.msg(name, "State: " + state);
    Logger.incDepth();
    try {
        generateTransitions(state, random, actions, transitions);
    } finally {
        Logger.decDepth();
    }
}

private void generateTransitions(
        SetTerm state,
        Random random,
        Set<Term> actions,
        List<Term> transitions) {

    int lightCount = state.size();
    int transitionCount = random.nextInt(3) + 1;

    java.util.stream.IntStream.range(0, transitionCount)
            .forEach(ignored -> addTransition(
                    state,
                    lightCount,
                    random,
                    actions,
                    transitions));
}

private void addTransition(
        SetTerm state,
        int lightCount,
        Random random,
        Set<Term> actions,
        List<Term> transitions) {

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

    logTransition(action, nextState);
}

private Set<Integer> selectChangedLights(
        int lightCount,
        Random random) {

    List<Integer> indexes = java.util.stream.IntStream
            .rangeClosed(1, lightCount)
            .boxed()
            .collect(java.util.stream.Collectors.toList());

    Collections.shuffle(indexes, random);

    int changeCount = random.nextInt(Math.min(2, lightCount)) + 1;
    return new HashSet<>(indexes.subList(0, changeCount));
}

private Set<Term> createNextState(
        SetTerm state,
        int lightCount,
        Set<Integer> changedLights) {

    return java.util.stream.IntStream
            .rangeClosed(1, lightCount)
            .mapToObj(index -> createNextValue(
                    state,
                    index,
                    changedLights.contains(index)))
            .collect(java.util.stream.Collectors.toCollection(
                    LinkedHashSet::new));
}

private Term createNextValue(
        SetTerm state,
        int index,
        boolean changed) {

    Term variable = createLightVariable(index);
    Term currentValue = state.get(variable);
    Term nextValue = changed
            ? Term.bool(!currentValue.getBooleanValue())
            : currentValue;

    return Term.keyVal(variable, nextValue);
}

private Term createLightVariable(int index) {
    return Term.tuple(
            Term.sym("light"),
            Term.integer(index));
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

private Term createResult(
        List<Term> transitions,
        Set<Term> actions) {

    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(transitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}