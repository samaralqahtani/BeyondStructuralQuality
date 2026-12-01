public Term apply(Term args) {
    Random random = new Random();
    int n = args.getIntValue();

    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = createStateChoices(n);

    List<Term> stateTransitions = new ArrayList<>();
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);

    for (List<Term> combo : stateCombos) {
        SetTerm currentState = createState(combo);
        logState(currentState);

        Set<Term> transitionsForState = generateTransitionsForState(n, random, currentState, actions, stateTransitions);
        logTransitions(transitionsForState);
    }

    return createResult(stateTransitions, actions);
}

private List<List<Term>> createStateChoices(int n) {
    List<List<Term>> choices = new ArrayList<>();
    for (int i = 0; i < n; i++) {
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
        stateSet.add(Term.keyVal(
            Term.tuple(Term.sym("light"), Term.integer(i)),
            Term.bool(combo.get(i - 1).equals(Term.sym("true")))
        ));
    }
    return Term.set(stateSet);
}

private void logState(SetTerm state) {
    if (verbose) {
        Logger.msg(name, "State: " + state);
        Logger.incDepth();
    }
}

private Set<Term> generateTransitionsForState(int n, Random random, SetTerm currentState, Set<Term> actions, List<Term> stateTransitions) {
    Set<Term> transitionsForState = new LinkedHashSet<>();
    int numTransitions = random.nextInt(3) + 1;

    for (int j = 0; j < numTransitions; j++) {
        Set<Term> effectsSet = new LinkedHashSet<>();
        Set<Term> nextState = new LinkedHashSet<>();

        Set<Integer> changedVariables = selectChangedVariables(n, random);
        updateStateAndEffects(n, currentState, effectsSet, nextState, changedVariables);

        if (effectsSet.isEmpty() || transitionsForState.contains(Term.set(effectsSet))) {
            j--;
            continue;
        }

        Term actionName = createActionName(random, n);
        actions.add(actionName);
        stateTransitions.add(Term.keyVal(Term.tuple(actionName, currentState), Term.set(nextState)));

        logActionAndNextState(actionName, nextState);
    }

    return transitionsForState;
}

private Set<Integer> selectChangedVariables(int n, Random random) {
    Set<Integer> changedVariables = new HashSet<>();
    int numChanges = random.nextInt(2) + 1;

    while (changedVariables.size() < numChanges) {
        changedVariables.add(random.nextInt(n) + 1);
    }

    return changedVariables;
}

private void updateStateAndEffects(int n, SetTerm currentState, Set<Term> effectsSet, Set<Term> nextState, Set<Integer> changedVariables) {
    for (int i = 1; i <= n; i++) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        boolean currentValue = currentState.get(variable).getBooleanValue();

        if (changedVariables.contains(i)) {
            boolean newValue = !currentValue;
            effectsSet.add(Term.keyVal(variable, Term.bool(newValue)));
            nextState.add(Term.keyVal(variable, Term.bool(newValue)));
        } else {
            nextState.add(Term.keyVal(variable, currentState.get(variable)));
        }
    }
}

private Term createActionName(Random random, int n) {
    return Term.tuple(Term.sym("push"), Term.integer(random.nextInt(n) + 1));
}

private void logActionAndNextState(Term actionName, Set<Term> nextState) {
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