public Term apply(Term args) {
    Random random = new Random();
    int n = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = createChoices(n);
    List<Term> stateTransitions = new ArrayList<>();
    
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
    for (List<Term> combo : stateCombos) {
        processStateCombo(combo, random, n, actions, stateTransitions);
    }
    
    if (verbose) {
        Logger.msg(name, "Transitions: " + stateTransitions.size());
        Logger.msg(name, "Actions:" + actions.size());
    }

    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}

private List<List<Term>> createChoices(int n) {
    List<List<Term>> choices = new ArrayList<>();
    for (int i = 0; i < n; i++) {
        List<Term> stateChoice = new ArrayList<>();
        stateChoice.add(Term.sym("true"));
        stateChoice.add(Term.sym("false"));
        choices.add(stateChoice);
    }
    return choices;
}

private void processStateCombo(List<Term> combo, Random random, int n, Set<Term> actions, List<Term> stateTransitions) {
    SetTerm currentState = buildCurrentState(combo);
    
    if (verbose) {
        Logger.msg(name, "State: " + currentState);
        Logger.incDepth();
    }
    
    generateTransitionsForState(currentState, random, n, actions, stateTransitions);
    Logger.decDepth();
}

private SetTerm buildCurrentState(List<Term> combo) {
    Set<Term> stateSet = new HashSet<>();
    for (int i = 1; i <= combo.size(); i++) {
        stateSet.add(Term.keyVal(
            Term.tuple(Term.sym("light"), Term.integer(i)),
            Term.bool(combo.get(i - 1).equals(Term.sym("true")))
        ));
    }
    return Term.set(stateSet);
}

private void generateTransitionsForState(SetTerm currentState, Random random, int n, Set<Term> actions, List<Term> stateTransitions) {
    Set<Term> transitionsForState = new LinkedHashSet<>();
    
    for (int j = 0; j < random.nextInt(3) + 1; j++) {
        generateTransition(currentState, random, n, actions, stateTransitions, transitionsForState);
    }
}

private void generateTransition(SetTerm currentState, Random random, int n, Set<Term> actions, 
                               List<Term> stateTransitions, Set<Term> transitionsForState) {
    Set<Integer> changeIndices = selectRandomIndices(random, n);
    TransitionResult result = buildNextStateAndEffects(currentState, changeIndices, n);
    
    if (result.effectsSet.isEmpty() || transitionsForState.contains(result.effects)) {
        return; // Skip this iteration
    }
    
    Term actionName = Term.tuple(Term.sym("push"), Term.integer(random.nextInt(n) + 1));
    actions.add(actionName);
    stateTransitions.add(Term.keyVal(Term.tuple(actionName, currentState), result.nextState));
    
    if (verbose) {
        Logger.msg(name, "Action: " + actionName);
        Logger.msg(name, "Next state: " + result.nextState);
    }
}

private Set<Integer> selectRandomIndices(Random random, int n) {
    int numChanges = random.nextInt(2) + 1;
    Set<Integer> indices = new HashSet<>();
    do {
        indices.add(random.nextInt(n) + 1);
    } while (indices.size() < numChanges);
    return indices;
}

private TransitionResult buildNextStateAndEffects(SetTerm currentState, Set<Integer> changeIndices, int n) {
    Set<Term> effectsSet = new LinkedHashSet<>();
    Set<Term> nextStateSet = new LinkedHashSet<>();
    
    for (int i = 1; i <= n; i++) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        
        if (changeIndices.contains(i)) {
            boolean currentValue = currentState.get(variable).getBooleanValue();
            Term newValue = Term.bool(!currentValue);
            effectsSet.add(Term.keyVal(variable, newValue));
            nextStateSet.add(Term.keyVal(variable, newValue));
        } else {
            nextStateSet.add(Term.keyVal(variable, currentState.get(variable)));
        }
    }
    
    return new TransitionResult(effectsSet, nextStateSet);
}

private static class TransitionResult {
    final Set<Term> effectsSet;
    final SetTerm nextState;
    final SetTerm effects;
    
    TransitionResult(Set<Term> effectsSet, Set<Term> nextStateSet) {
        this.effectsSet = effectsSet;
        this.nextState = Term.set(nextStateSet);
        this.effects = Term.set(effectsSet);
    }
}