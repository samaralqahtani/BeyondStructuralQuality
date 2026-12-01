public Term apply(Term args) {
    Random r = new Random();
    int n = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> state_transitions = new ArrayList<>();
    
    List<List<Term>> choices = createStateChoices(n);
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
    
    for (List<Term> combo : stateCombos) {
        SetTerm currentState = createCurrentState(combo);
        
        if (verbose) {
            logStateInfo(currentState);
        }
        
        processStateTransitions(r, n, currentState, actions, state_transitions);
    }
    
    if (verbose) {
        Logger.msg(name, "Transitions: " + state_transitions.size());
        Logger.msg(name, "Actions:" + actions.size());
    }

    LockableList rList = new LockableList();
    rList.add(Term.keyVal(TransKey, Term.list(state_transitions)));
    rList.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(rList);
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

private SetTerm createCurrentState(List<Term> combo) {
    Set<Term> s_set = new HashSet<>();
    for (int i = 1; i <= combo.size(); i++) {
        s_set.add(Term.keyVal(
            Term.tuple(Term.sym("light"), Term.integer(i)),
            Term.bool(combo.get(i - 1).equals(Term.sym("true")))
        ));
    }
    return Term.set(s_set);
}

private void logStateInfo(SetTerm currentState) {
    Logger.msg(name, "State: " + currentState);
    Logger.incDepth();
}

private void processStateTransitions(Random r, int n, SetTerm currentState, 
                                   Set<Term> actions, List<Term> state_transitions) {
    Set<Term> transitionsForState = new LinkedHashSet<>();
    
    int transitionCount = r.nextInt(3) + 1;
    for (int j = 0; j < transitionCount; j++) {
        TransitionData data = createTransitionData(r, n, currentState);
        
        if (data.effectsSet.isEmpty() || transitionsForState.contains(Term.set(data.effectsSet))) {
            j--;
            continue;
        }
        
        Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
        actions.add(actionName);
        state_transitions.add(Term.keyVal(
            Term.tuple(actionName, currentState), 
            Term.set(data.nextState)
        ));
        transitionsForState.add(Term.set(data.effectsSet));
        
        if (verbose) {
            Logger.msg(name, "Action: " + actionName);
            Logger.msg(name, "Next state: " + data.nextState);
        }
    }
    Logger.decDepth();
}

private TransitionData createTransitionData(Random r, int n, SetTerm currentState) {
    Set<Term> effectsSet = new LinkedHashSet<>();
    Set<Term> nextState = new LinkedHashSet<>();
    
    Set<Integer> usedIndices = generateUsedIndices(r, n);
    
    for (int i = 1; i <= n; i++) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        
        if (usedIndices.contains(i)) {
            Term newValue = Term.bool(!currentState.get(variable).getBooleanValue());
            effectsSet.add(Term.keyVal(variable, newValue));
            nextState.add(Term.keyVal(variable, newValue));
        } else {
            nextState.add(Term.keyVal(variable, currentState.get(variable)));
        }
    }
    
    return new TransitionData(effectsSet, nextState);
}

private Set<Integer> generateUsedIndices(Random r, int n) {
    int numChanges = r.nextInt(2) + 1;
    Set<Integer> used = new HashSet<>();
    while (used.size() < numChanges) {
        used.add(r.nextInt(n) + 1);
    }
    return used;
}

private static class TransitionData {
    final Set<Term> effectsSet;
    final Set<Term> nextState;
    
    TransitionData(Set<Term> effectsSet, Set<Term> nextState) {
        this.effectsSet = effectsSet;
        this.nextState = nextState;
    }
}