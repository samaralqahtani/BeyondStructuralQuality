public Term apply(Term args) {
    Random r = new Random();
    int n = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = createStateChoices(n);
    List<Term> stateTransitions = new ArrayList<>();
    
    generateStateTransitions(r, n, choices, actions, stateTransitions);
    
    if (verbose) {
        Logger.msg(name, "Transitions: " + stateTransitions.size());
        Logger.msg(name, "Actions: " + actions.size());
    }

    LockableList rList = new LockableList();
    rList.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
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

private void generateStateTransitions(Random r, int n, List<List<Term>> choices, 
                                    Set<Term> actions, List<Term> stateTransitions) {
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
    for (List<Term> combo : stateCombos) {
        SetTerm currentState = createCurrentState(combo);
        
        if (verbose) {
            Logger.msg(name, "State: " + currentState);
            Logger.incDepth();
        }
        
        generateTransitionsForState(r, n, currentState, actions, stateTransitions);
        Logger.decDepth();
    }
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

private void generateTransitionsForState(Random r, int n, SetTerm currentState,
                                      Set<Term> actions, List<Term> stateTransitions) {
    Set<Term> transitionsForState = new LinkedHashSet<>();
    
    for (int j = 0; j < r.nextInt(3) + 1; j++) {
        Set<Term> effectsSet = new LinkedHashSet<>();
        Set<Term> nextState = new LinkedHashSet<>();
        
        Set<Integer> changedLights = selectRandomLights(r, n);
        
        for (int i = 1; i <= n; i++) {
            Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
            
            if (changedLights.contains(i)) {
                effectsSet.add(Term.keyVal(variable, 
                    Term.bool(!currentState.get(variable).getBooleanValue())));
                nextState.add(Term.keyVal(variable, 
                    Term.bool(!currentState.get(variable).getBooleanValue())));
            } else {
                nextState.add(Term.keyVal(variable, currentState.get(variable)));
            }
        }
         
        SetTerm effects = Term.set(effectsSet);
        
        if (effectsSet.isEmpty() || transitionsForState.contains(effects)) {
            j--;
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

private Set<Integer> selectRandomLights(Random r, int n) {
    int numChanges = r.nextInt(2) + 1;
    Set<Integer> used = new HashSet<>();
    do {
        used.add(r.nextInt(n) + 1);
    } while (used.size() < numChanges);
    return used;
}