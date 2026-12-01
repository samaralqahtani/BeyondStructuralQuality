public Term apply(Term args) {
    Random r = new Random();
    int n = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = createStateChoices(n);
    List<Term> stateTransitions = new ArrayList<>();
    
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
    for (List<Term> combo : stateCombos) {
        SetTerm currentState = buildStateFromCombo(combo, n);
        
        if (verbose) {
            logStateInfo(currentState);
        }
        
        processStateTransitions(r, n, currentState, actions, stateTransitions);
        
        if (verbose) {
            Logger.decDepth();
        }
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

private List<List<Term>> createStateChoices(int n) {
    List<List<Term>> choices = new ArrayList<>();
    List<Term> stateChoice = new ArrayList<>();
    stateChoice.add(Term.sym("true"));
    stateChoice.add(Term.sym("false"));
    
    for (int i = 0; i < n; i++) {
        choices.add(new ArrayList<>(stateChoice));
    }
    return choices;
}

private SetTerm buildStateFromCombo(List<Term> combo, int n) {
    Set<Term> stateSet = new HashSet<>();
    for (int i = 1; i <= combo.size(); i++) {
        stateSet.add(
            Term.keyVal(
                Term.tuple(Term.sym("light"), Term.integer(i)),
                Term.bool(combo.get(i-1).equals(Term.sym("true")))
            )
        );
    }
    return Term.set(stateSet);
}

private void logStateInfo(SetTerm state) {
    Logger.msg(name, "State: " + state);
    Logger.incDepth();
}

private void processStateTransitions(Random r, int n, SetTerm currentState, 
                                   Set<Term> actions, List<Term> stateTransitions) {
    Set<Term> transitionsForState = new LinkedHashSet<>();
    
    int transitionCount = r.nextInt(3) + 1;
    for (int j = 0; j < transitionCount; j++) {
        TransitionData data = createTransitionData(r, n, currentState);
        
        if (data.effectsSet.isEmpty() || transitionsForState.contains(data.effects)) {
            j--; // Retry this iteration
            continue;
        }
        
        Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
        actions.add(actionName);
        stateTransitions.add(Term.keyVal(Term.tuple(actionName, currentState), data.nextState));
        
        if (verbose) {
            Logger.msg(name, "Action: " + actionName);
            Logger.msg(name, "Next state: " + data.nextState);
        }
    }
}

private TransitionData createTransitionData(Random r, int n, SetTerm currentState) {
    Set<Term> effectsSet = new LinkedHashSet<>();
    Set<Term> nextStateSet = new LinkedHashSet<>();
    
    int numChanges = r.nextInt(2) + 1;
    Set<Integer> usedIndices = generateUniqueIndices(r, n, numChanges);
    
    for (int i = 1; i <= n; i++) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        
        if (usedIndices.contains(i)) {
            boolean currentValue = currentState.get(variable).getBooleanValue();
            Term newValue = Term.bool(!currentValue);
            
            effectsSet.add(Term.keyVal(variable, newValue));
            nextStateSet.add(Term.keyVal(variable, newValue));
        } else {
            nextStateSet.add(Term.keyVal(variable, currentState.get(variable)));
        }
    }
    
    return new TransitionData(effectsSet, nextStateSet);
}

private Set<Integer> generateUniqueIndices(Random r, int n, int count) {
    Set<Integer> used = new HashSet<>();
    do {
        used.add(r.nextInt(n) + 1);
    } while (used.size() < count);
    return used;
}

private static class TransitionData {
    final Set<Term> effectsSet;
    final SetTerm effects;
    final SetTerm nextState;
    
    TransitionData(Set<Term> effectsSet, Set<Term> nextStateSet) {
        this.effectsSet = effectsSet;
        this.effects = Term.set(effectsSet);
        this.nextState = Term.set(nextStateSet);
    }
}