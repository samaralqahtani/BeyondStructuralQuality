public Term apply(Term args) {
    Random random = new Random();
    int n = args.getIntValue();

    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = initializeChoices(n);
    List<Term> stateTransitions = new ArrayList<>();

    processStateCombinations(new ComboIterator<>(choices), random, n, actions, stateTransitions);

    return buildResult(stateTransitions, actions);
}

private List<List<Term>> initializeChoices(int n) {
    List<List<Term>> choices = new ArrayList<>();
    for (int i = 0; i < n; i++) {
        choices.add(Arrays.asList(Term.sym("true"), Term.sym("false")));
    }
    return choices;
}

private void processStateCombinations(ComboIterator<Term> stateCombos, Random random, int n, Set<Term> actions, List<Term> stateTransitions) {
    for (List<Term> combo : stateCombos) {
        SetTerm currentState = createState(combo);
        logVerbose(() -> Logger.msg(name, "State: " + currentState), true);

        generateTransitions(random, n, currentState, actions, stateTransitions);
        logVerbose(Logger::decDepth, false);
    }
}

private SetTerm createState(List<Term> combo) {
    Set<Term> stateSet = new HashSet<>();
    for (int i = 1; i <= combo.size(); i++) {
        stateSet.add(Term.keyVal(
                Term.tuple(Term.sym("light"), Term.integer(i)),
                Term.bool(combo.get(i - 1).equals(Term.sym("true")))
        ));
    }
    return Term.set(stateSet);
}

private void generateTransitions(Random random, int n, SetTerm currentState, Set<Term> actions, List<Term> stateTransitions) {
    int numTransitions = random.nextInt(3) + 1;

    for (int j = 0; j < numTransitions; j++) {
        Set<Term> effectsSet = new LinkedHashSet<>();
        Set<Term> nextState = new LinkedHashSet<>();

        Set<Integer> changedIndices = generateChangedIndices(random, n);
        populateNextStateAndEffects(n, currentState, effectsSet, nextState, changedIndices);

        if (isInvalidTransition(effectsSet, stateTransitions)) {
            j--;
            continue;
        }

        Term actionName = createActionName(random, n);
        actions.add(actionName);
        stateTransitions.add(Term.keyVal(Term.tuple(actionName, currentState), Term.set(nextState)));

        logVerbose(() -> {
            Logger.msg(name, "Action: " + actionName);
            Logger.msg(name, "Next state: " + nextState);
        }, true);
    }
}

private Set<Integer> generateChangedIndices(Random random, int n) {
    Set<Integer> changedIndices = new HashSet<>();
    int numChanges = random.nextInt(2) + 1;
    while (changedIndices.size() < numChanges) {
        changedIndices.add(random.nextInt(n) + 1);
    }
    return changedIndices;
}

private void populateNextStateAndEffects(int n, SetTerm currentState, Set<Term> effectsSet, Set<Term> nextState, Set<Integer> changedIndices) {
    for (int i = 1; i <= n; i++) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        boolean currentValue = currentState.get(variable).getBooleanValue();

        if (changedIndices.contains(i)) {
            boolean newValue = !currentValue;
            effectsSet.add(Term.keyVal(variable, Term.bool(newValue)));
            nextState.add(Term.keyVal(variable, Term.bool(newValue)));
        } else {
            nextState.add(Term.keyVal(variable, Term.bool(currentValue)));
        }
    }
}

private boolean isInvalidTransition(Set<Term> effectsSet, List<Term> stateTransitions) {
    return effectsSet.isEmpty() || stateTransitions.stream()
            .anyMatch(transition -> transition.getValue().equals(Term.set(effectsSet)));
}

private Term createActionName(Random random, int n) {
    return Term.tuple(Term.sym("push"), Term.integer(random.nextInt(n) + 1));
}

private Term buildResult(List<Term> stateTransitions, Set<Term> actions) {
    logVerbose(() -> {
        Logger.msg(name, "Transitions: " + stateTransitions.size());
        Logger.msg(name, "Actions: " + actions.size());
    }, true);

    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
    resultList.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(resultList);
}

private void logVerbose(Runnable logAction, boolean increaseDepth) {
    if (verbose) {
        if (increaseDepth) Logger.incDepth();
        logAction.run();
    }
}