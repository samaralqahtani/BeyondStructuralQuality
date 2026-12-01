public Term apply(Term args) {
    Random r = new Random();
    int n = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = createStateChoices(n);
    List<Term> stateTransitions = new ArrayList<>();
    
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
    for (List<Term> combo : stateCombos) {
        processStateCombination(r, n, combo, actions, stateTransitions);
    }
    
    if (verbose) {
        Logger.msg(name, "Transitions: " + stateTransitions.size());
        Logger.msg(name, "Actions:" + actions.size());
    }

    LockableList rList = new LockableList();
    rList.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
    rList.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(rList);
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

private void processStateCombination(Random r, int n, List<Term> combo, Set<Term> actions, List<Term> stateTransitions) {
    SetTerm currentState = createCurrentState(combo);
    
    if (verbose) {
        Logger.msg(name, "State: " + currentState);
        Logger.incDepth();
    }
    
    Set<Term> transitionsForState = new LinkedHashSet<>();
    generateTransitionsForState(r, n, currentState, transitionsForState, actions, stateTransitions);
    
    Logger.decDepth();
}

private SetTerm createCurrentState(List<Term> combo) {
    Set<Term> stateSet = new HashSet<>();
    for (int i = 1; i <= combo.size(); i++) {
        stateSet.add(Term.keyVal(
            Term.tuple(Term.sym("light"), Term.integer(i)),
            Term.bool(combo.get(i - 1).equals(Term.sym("true")))
        ));
    }
    return Term.set(stateSet);
}

private void generateTransitionsForState(Random r, int n, SetTerm currentState, Set<Term> transitionsForState, 
                                        Set<Term> actions, List<Term> stateTransitions) {
    int transitionCount = r.nextInt(3) + 1;
    for (int j = 0; j < transitionCount; j++) {
        Set<Term> effectsSet = new LinkedHashSet<>();
        Set<Term> nextState = new LinkedHashSet<>();
        Set<Integer> changedLights = selectChangedLights(r, n);
        
        createEffectsAndNextState(n, currentState, changedLights, effectsSet, nextState);
        
        if (effectsSet.isEmpty() || transitionsForState.contains(Term.set(effectsSet))) {
            j--; // Retry this iteration
            continue;
        }
        
        Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
        actions.add(actionName);
        stateTransitions.add(Term.keyVal(Term.tuple(actionName, currentState), Term.set(nextState)));
        
        if (verbose) {
            Logger.msg(name, "Action: " + actionName);
            Logger.msg(name, "Next state: " + nextState);
        }
    }
}

private Set<Integer> selectChangedLights(Random r, int n) {
    int numChanges = r.nextInt(2) + 1;
    Set<Integer> used = new HashSet<>();
    do {
        used.add(r.nextInt(n) + 1);
    } while (used.size() < numChanges);
    return used;
}

private void createEffectsAndNextState(int n, SetTerm currentState, Set<Integer> changedLights, 
                                     Set<Term> effectsSet, Set<Term> nextState) {
    for (int i = 1; i <= n; i++) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        
        if (changedLights.contains(i)) {
            Term currentValue = currentState.get(variable);
            if (currentValue != null) {
                Term newValue = Term.bool(!currentValue.getBooleanValue());
                effectsSet.add(Term.keyVal(variable, newValue));
                nextState.add(Term.keyVal(variable, newValue));
            }
        } else {
            Term value = currentState.get(variable);
            if (value != null) {
                nextState.add(Term.keyVal(variable, value));
            }
        }
    }
}