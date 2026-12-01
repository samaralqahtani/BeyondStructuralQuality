public Term apply(Term args) {
    Random random = new Random();
    int numStates = args.getIntValue();

    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> stateChoices = generateStateChoices(numStates);
    List<Term> stateTransitions = new ArrayList<>();

    ComboIterator<Term> stateCombos = new ComboIterator<>(stateChoices);
    for (List<Term> combo : stateCombos) {
        SetTerm currentState = createState(combo);
        logState(currentState);

        Set<Term> transitionsForState = generateTransitionsForState(random, numStates, currentState, actions, stateTransitions);
        logTransitions(transitionsForState);
    }

    return createResult(stateTransitions, actions);
}

private List<List<Term>> generateStateChoices(int numStates) {
    List<List<Term>> choices = new ArrayList<>();
    for (int i = 0; i < numStates; i++) {
        List<Term> stateChoice = new ArrayList<>();
        stateChoice.add(Term.sym("true"));
        stateChoice.add(Term.sym("false"));
        choices.add(stateChoice);
    }
    return choices;
}

private SetTerm createState(List<Term> combo) {
    Set<Term> stateSet = new HashSet<>();
    for (int i = 1; i <= combo.size(); i++) {
        stateSet.add(Term.keyVal(Term.tuple(Term.sym("light"), Term.integer(i)),
                Term.bool(combo.get(i - 1).equals(Term.sym("true")))));
    }
    return Term.set(stateSet);
}

private void logState(SetTerm state) {
    if (verbose) {
        Logger.msg(name, "State: " + state);
        Logger.incDepth();
    }
}

private Set<Term> generateTransitionsForState(Random random, int numStates, SetTerm currentState, Set<Term> actions, List<Term> stateTransitions) {
    Set<Term> transitionsForState = new LinkedHashSet<>();
    int numTransitions = random.nextInt(3) + 1;

    for (int j = 0; j < numTransitions; j++) {
        Set<Term> effectsSet = new LinkedHashSet<>();
        Set<Term> nextState = new LinkedHashSet<>();

        Set<Integer> changedVariables = selectChangedVariables(random, numStates);
        updateStateAndEffects(numStates, currentState, effectsSet, nextState, changedVariables);

        if (isDuplicateTransition(effectsSet, transitionsForState)) {
            j--;
            continue;
        }

        Term actionName = createActionName(random, numStates);
        actions.add(actionName);
        stateTransitions.add(Term.keyVal(Term.tuple(actionName, currentState), Term.set(nextState)));

        logAction(actionName, nextState);
    }

    return transitionsForState;
}

private Set<Integer> selectChangedVariables(Random random, int numStates) {
    Set<Integer> changedVariables = new HashSet<>();
    int numChanges = random.nextInt(2) + 1;
    while (changedVariables.size() < numChanges) {
        changedVariables.add(random.nextInt(numStates) + 1);
    }
    return changedVariables;
}

private void updateStateAndEffects(int numStates, SetTerm currentState, Set<Term> effectsSet, Set<Term> nextState, Set<Integer> changedVariables) {
    for (int i = 1; i <= numStates; i++) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        boolean currentValue = currentState.get(variable).getBooleanValue();

        if (changedVariables.contains(i)) {
            boolean newValue = !currentValue;
            effectsSet.add(Term.keyVal(variable, Term.bool(newValue)));
            nextState.add(Term.keyVal(variable, Term.bool(newValue)));
        } else {
            nextState.add(Term.keyVal(variable, Term.bool(currentValue)));
        }
    }
}

private boolean isDuplicateTransition(Set<Term> effectsSet, Set<Term> transitionsForState) {
    return effectsSet.isEmpty() || transitionsForState.contains(Term.set(effectsSet));
}

private Term createActionName(Random random, int numStates) {
    return Term.tuple(Term.sym("push"), Term.integer(random.nextInt(numStates) + 1));
}

private void logAction(Term actionName, Set<Term> nextState) {
    if (verbose) {
        Logger.msg(name, "Action: " + actionName);
        Logger.msg(name, "Next state: " + nextState);
    }
}

private void logTransitions(Set<Term> transitionsForState) {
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