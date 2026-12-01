public Term apply(Term args) {
    Random random = new Random();
    int n = args.getIntValue();

    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = generateStateChoices(n);

    List<Term> stateTransitions = new ArrayList<>();
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);

    for (List<Term> combo : stateCombos) {
        SetTerm currentState = createStateFromCombo(combo);
        logVerbose(() -> Logger.msg(name, "State: " + currentState), true);

        generateTransitionsForState(n, random, currentState, actions, stateTransitions);
    }

    return buildResult(stateTransitions, actions);
}

private List<List<Term>> generateStateChoices(int n) {
    List<List<Term>> choices = new ArrayList<>();
    for (int i = 0; i < n; i++) {
        choices.add(List.of(Term.sym("true"), Term.sym("false")));
    }
    return choices;
}

private SetTerm createStateFromCombo(List<Term> combo) {
    Set<Term> stateSet = new HashSet<>();
    for (int i = 1; i <= combo.size(); i++) {
        stateSet.add(Term.keyVal(
            Term.tuple(Term.sym("light"), Term.integer(i)),
            Term.bool(combo.get(i - 1).equals(Term.sym("true")))
        ));
    }
    return Term.set(stateSet);
}

private void generateTransitionsForState(int n, Random random, SetTerm currentState, Set<Term> actions, List<Term> stateTransitions) {
    int numTransitions = random.nextInt(3) + 1;

    for (int j = 0; j < numTransitions; j++) {
        Set<Term> effectsSet = new LinkedHashSet<>();
        Set<Term> nextState = new LinkedHashSet<>();

        Set<Integer> changedVariables = selectRandomVariables(n, random);
        computeNextStateAndEffects(n, currentState, effectsSet, nextState, changedVariables);

        if (isInvalidTransition(effectsSet, stateTransitions, currentState)) {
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
    logVerbose(Logger::decDepth, true);
}

private Set<Integer> selectRandomVariables(int n, Random random) {
    Set<Integer> changedVariables = new HashSet<>();
    int numChanges = random.nextInt(2) + 1;

    while (changedVariables.size() < numChanges) {
        changedVariables.add(random.nextInt(n) + 1);
    }

    return changedVariables;
}

private void computeNextStateAndEffects(int n, SetTerm currentState, Set<Term> effectsSet, Set<Term> nextState, Set<Integer> changedVariables) {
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

private boolean isInvalidTransition(Set<Term> effectsSet, List<Term> stateTransitions, SetTerm currentState) {
    return effectsSet.isEmpty() || stateTransitions.stream()
        .anyMatch(transition -> transition.getKey().equals(Term.tuple(currentState, Term.set(effectsSet))));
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

private void logVerbose(Runnable logAction, boolean condition) {
    if (verbose && condition) {
        logAction.run();
    }
}