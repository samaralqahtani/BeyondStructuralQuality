public Term apply(Term args) {
    Random random = new Random();
    int n = args.getIntValue();

    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = createStateChoices(n);

    List<Term> stateTransitions = new ArrayList<>();
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);

    for (List<Term> combo : stateCombos) {
        SetTerm state = createState(combo);
        logState(state);

        List<Term> transitionsForState = generateTransitionsForState(random, n, state, actions);
        stateTransitions.addAll(transitionsForState);
    }

    logSummary(stateTransitions.size(), actions.size());

    return createResult(stateTransitions, actions);
}

private List<List<Term>> createStateChoices(int n) {
    List<List<Term>> choices = new ArrayList<>();
    for (int i = 0; i < n; i++) {
        choices.add(List.of(Term.sym("true"), Term.sym("false")));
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

private List<Term> generateTransitionsForState(Random random, int n, SetTerm state, Set<Term> actions) {
    List<Term> transitionsForState = new ArrayList<>();
    int numTransitions = random.nextInt(3) + 1;

    for (int j = 0; j < numTransitions; j++) {
        TransitionData transitionData = createTransitionData(random, n, state);

        if (transitionData.effectsSet.isEmpty() || containsTransition(transitionsForState, transitionData.effectsSet, state)) {
            j--;
            continue;
        }

        Term actionName = createActionName(random, n);
        actions.add(actionName);
        transitionsForState.add(Term.keyVal(Term.tuple(actionName, state), Term.set(transitionData.nextState)));

        logAction(actionName, transitionData.nextState);
    }

    Logger.decDepth();
    return transitionsForState;
}

private TransitionData createTransitionData(Random random, int n, SetTerm state) {
    Set<Term> effectsSet = new LinkedHashSet<>();
    Set<Term> nextState = new LinkedHashSet<>();
    Set<Integer> usedIndices = generateRandomIndices(random, n);

    for (int i = 1; i <= n; i++) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        boolean currentValue = state.get(variable).getBooleanValue();

        if (usedIndices.contains(i)) {
            boolean newValue = !currentValue;
            effectsSet.add(Term.keyVal(variable, Term.bool(newValue)));
            nextState.add(Term.keyVal(variable, Term.bool(newValue)));
        } else {
            nextState.add(Term.keyVal(variable, Term.bool(currentValue)));
        }
    }

    return new TransitionData(effectsSet, nextState);
}

private Set<Integer> generateRandomIndices(Random random, int n) {
    Set<Integer> usedIndices = new HashSet<>();
    int numChanges = random.nextInt(2) + 1;

    while (usedIndices.size() < numChanges) {
        usedIndices.add(random.nextInt(n) + 1);
    }

    return usedIndices;
}

private boolean containsTransition(List<Term> transitions, Set<Term> effectsSet, SetTerm state) {
    Term effectsTerm = Term.set(effectsSet);
    return transitions.stream()
            .anyMatch(transition -> transition.getKey().equals(Term.tuple(effectsTerm, state)));
}

private Term createActionName(Random random, int n) {
    return Term.tuple(Term.sym("push"), Term.integer(random.nextInt(n) + 1));
}

private void logAction(Term actionName, Set<Term> nextState) {
    if (verbose) {
        Logger.msg(name, "Action: " + actionName);
        Logger.msg(name, "Next state: " + nextState);
    }
}

private void logSummary(int transitionCount, int actionCount) {
    if (verbose) {
        Logger.msg(name, "Transitions: " + transitionCount);
        Logger.msg(name, "Actions: " + actionCount);
    }
}

private Term createResult(List<Term> stateTransitions, Set<Term> actions) {
    LockableList resultList = new LockableList();
    resultList.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
    resultList.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(resultList);
}

private static class TransitionData {
    Set<Term> effectsSet;
    Set<Term> nextState;

    TransitionData(Set<Term> effectsSet, Set<Term> nextState) {
        this.effectsSet = effectsSet;
        this.nextState = nextState;
    }
}