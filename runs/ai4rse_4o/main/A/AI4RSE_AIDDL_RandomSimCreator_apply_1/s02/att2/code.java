public Term apply(Term args) {
    Random random = new Random();
    int n = args.getIntValue();

    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = initializeChoices(n);
    List<Term> stateTransitions = new ArrayList<>();

    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
    processStateCombinations(random, n, actions, stateTransitions, stateCombos);

    return createResult(stateTransitions, actions);
}

private List<List<Term>> initializeChoices(int n) {
    List<List<Term>> choices = new ArrayList<>();
    for (int i = 0; i < n; i++) {
        choices.add(Arrays.asList(Term.sym("true"), Term.sym("false")));
    }
    return choices;
}

private void processStateCombinations(Random random, int n, Set<Term> actions, List<Term> stateTransitions, ComboIterator<Term> stateCombos) {
    for (List<Term> combo : stateCombos) {
        SetTerm currentState = createState(combo);
        logVerboseState(currentState);
        generateTransitionsForState(random, n, currentState, actions, stateTransitions);
        logVerboseDepthDecrease();
    }
}

private SetTerm createState(List<Term> combo) {
    Set<Term> stateSet = new HashSet<>();
    for (int i = 1; i <= combo.size(); i++) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        Term value = Term.bool(combo.get(i - 1).equals(Term.sym("true")));
        stateSet.add(Term.keyVal(variable, value));
    }
    return Term.set(stateSet);
}

private void logVerboseState(SetTerm state) {
    if (verbose) {
        Logger.msg(name, "State: " + state);
        Logger.incDepth();
    }
}

private void generateTransitionsForState(Random random, int n, SetTerm currentState, Set<Term> actions, List<Term> stateTransitions) {
    int numTransitions = random.nextInt(3) + 1;
    for (int j = 0; j < numTransitions; j++) {
        Set<Term> effectsSet = new LinkedHashSet<>();
        Set<Term> nextState = generateNextState(random, n, currentState, effectsSet);

        if (isDuplicateOrEmptyTransition(effectsSet, stateTransitions, currentState)) {
            j--;
            continue;
        }

        Term actionName = createActionName(random, n);
        actions.add(actionName);
        stateTransitions.add(Term.keyVal(Term.tuple(actionName, currentState), Term.set(nextState)));

        logVerboseAction(actionName, nextState);
    }
}

private boolean isDuplicateOrEmptyTransition(Set<Term> effectsSet, List<Term> stateTransitions, SetTerm currentState) {
    return effectsSet.isEmpty() || stateTransitions.stream().anyMatch(transition -> transition.equals(Term.keyVal(Term.tuple(null, currentState), Term.set(effectsSet))));
}

private Set<Term> generateNextState(Random random, int n, SetTerm currentState, Set<Term> effectsSet) {
    Set<Term> nextState = new LinkedHashSet<>();
    Set<Integer> changedIndices = generateChangedIndices(random, n);

    for (int i = 1; i <= n; i++) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        boolean isChanged = changedIndices.contains(i);

        if (isChanged) {
            boolean newValue = !currentState.get(variable).getBooleanValue();
            effectsSet.add(Term.keyVal(variable, Term.bool(newValue)));
            nextState.add(Term.keyVal(variable, Term.bool(newValue)));
        } else {
            nextState.add(Term.keyVal(variable, currentState.get(variable)));
        }
    }

    return nextState;
}

private Set<Integer> generateChangedIndices(Random random, int n) {
    Set<Integer> changedIndices = new HashSet<>();
    int numChanges = random.nextInt(2) + 1;

    while (changedIndices.size() < numChanges) {
        changedIndices.add(random.nextInt(n) + 1);
    }

    return changedIndices;
}

private Term createActionName(Random random, int n) {
    return Term.tuple(Term.sym("push"), Term.integer(random.nextInt(n) + 1));
}

private void logVerboseAction(Term actionName, Set<Term> nextState) {
    if (verbose) {
        Logger.msg(name, "Action: " + actionName);
        Logger.msg(name, "Next state: " + nextState);
    }
}

private void logVerboseDepthDecrease() {
    if (verbose) {
        Logger.decDepth();
    }
}

private Term createResult(List<Term> stateTransitions, Set<Term> actions) {
    if (verbose) {
        Logger.msg(name, "Transitions: " + stateTransitions.size());
        Logger.msg(name, "Actions: " + actions.size());
    }

    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
    resultList.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(resultList);
}