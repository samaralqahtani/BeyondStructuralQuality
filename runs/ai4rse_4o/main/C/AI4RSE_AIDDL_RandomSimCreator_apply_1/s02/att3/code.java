public Term apply(Term args) {
    Random random = new Random();
    int numStates = args.getIntValue();

    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> stateChoices = generateStateChoices(numStates);
    List<Term> stateTransitions = new ArrayList<>();

    ComboIterator<Term> stateCombos = new ComboIterator<>(stateChoices);
    for (List<Term> combo : stateCombos) {
        SetTerm currentState = createState(combo);
        logVerboseState(currentState);

        generateTransitionsForState(random, numStates, currentState, actions, stateTransitions);
    }

    return createResult(stateTransitions, actions);
}

private List<List<Term>> generateStateChoices(int numStates) {
    List<List<Term>> choices = new ArrayList<>();
    for (int i = 0; i < numStates; i++) {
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

private void logVerboseState(SetTerm state) {
    if (verbose) {
        Logger.msg(name, "State: " + state);
        Logger.incDepth();
    }
}

private void generateTransitionsForState(Random random, int numStates, SetTerm currentState, Set<Term> actions, List<Term> stateTransitions) {
    int numTransitions = random.nextInt(3) + 1;

    for (int j = 0; j < numTransitions; j++) {
        Transition transition = createTransition(random, numStates, currentState);

        if (transition == null || isDuplicateTransition(transition, stateTransitions)) {
            j--;
            continue;
        }

        actions.add(transition.actionName);
        stateTransitions.add(transition.toTerm());

        logVerboseAction(transition.actionName, transition.nextState);
    }

    if (verbose) {
        Logger.decDepth();
    }
}

private Transition createTransition(Random random, int numStates, SetTerm currentState) {
    Set<Term> effectsSet = new LinkedHashSet<>();
    Set<Term> nextState = new LinkedHashSet<>();

    Set<Integer> changedVariables = selectRandomVariables(random, numStates);
    updateStateAndEffects(currentState, numStates, changedVariables, effectsSet, nextState);

    if (effectsSet.isEmpty()) {
        return null;
    }

    Term actionName = createActionName(random, numStates);
    return new Transition(actionName, currentState, nextState);
}

private Set<Integer> selectRandomVariables(Random random, int numStates) {
    Set<Integer> changedVariables = new HashSet<>();
    int numChanges = random.nextInt(2) + 1;

    while (changedVariables.size() < numChanges) {
        changedVariables.add(random.nextInt(numStates) + 1);
    }

    return changedVariables;
}

private void updateStateAndEffects(SetTerm currentState, int numStates, Set<Integer> changedVariables, Set<Term> effectsSet, Set<Term> nextState) {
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

private boolean isDuplicateTransition(Transition transition, List<Term> stateTransitions) {
    for (Term existingTransition : stateTransitions) {
        if (existingTransition.getKey().equals(transition.toTerm().getKey())) {
            return true;
        }
    }
    return false;
}

private Term createActionName(Random random, int numStates) {
    return Term.tuple(Term.sym("push"), Term.integer(random.nextInt(numStates) + 1));
}

private void logVerboseAction(Term actionName, Set<Term> nextState) {
    if (verbose) {
        Logger.msg(name, "Action: " + actionName);
        Logger.msg(name, "Next state: " + nextState);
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

private static class Transition {
    Term actionName;
    SetTerm currentState;
    Set<Term> nextState;

    Transition(Term actionName, SetTerm currentState, Set<Term> nextState) {
        this.actionName = actionName;
        this.currentState = currentState;
        this.nextState = nextState;
    }

    Term toTerm() {
        return Term.keyVal(Term.tuple(actionName, currentState), Term.set(nextState));
    }
}