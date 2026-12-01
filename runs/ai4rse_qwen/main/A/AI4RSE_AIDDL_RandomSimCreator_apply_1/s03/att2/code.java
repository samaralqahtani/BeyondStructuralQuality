public Term apply( Term args ) {
    Random r = new Random();
    int n = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = createStateChoices(n);
    List<Term> state_transitions = new ArrayList<Term>();
    
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
    for ( List<Term> combo : stateCombos ) {
        SetTerm currentState = createCurrentState(combo);
        processStateTransitions(r, n, currentState, actions, state_transitions);
    }
    
    return createResultTerm(state_transitions, actions);
}

private List<List<Term>> createStateChoices(int n) {
    List<List<Term>> choices = new ArrayList<List<Term>>();
    for ( int i = 0 ; i < n ; i++ ) {
        List<Term> stateChoice = Arrays.asList(Term.sym("true"), Term.sym("false"));
        choices.add(stateChoice);
    }
    return choices;
}

private SetTerm createCurrentState(List<Term> combo) {
    Set<Term> stateTerms = new HashSet<>();
    for ( int i = 1 ; i <= combo.size() ; i++ ) {
        Term lightVariable = Term.tuple(Term.sym("light"), Term.integer(i));
        boolean isLightOn = combo.get(i-1).equals(Term.sym("true"));
        stateTerms.add(Term.keyVal(lightVariable, Term.bool(isLightOn)));
    }
    return Term.set(stateTerms);
}

private void processStateTransitions(Random r, int n, SetTerm currentState, 
                                   Set<Term> actions, List<Term> state_transitions) {
    if (verbose) {
        Logger.msg(name, "State: " + currentState);
        Logger.incDepth();
    }
    
    Set<Set<Term>> generatedEffects = new LinkedHashSet<>();
    int transitionCount = r.nextInt(3) + 1;
    
    for ( int j = 0 ; j < transitionCount ; j++ ) {
        TransitionData transitionData = generateTransition(r, n, currentState, generatedEffects);
        
        if (transitionData == null) {
            j--; // Retry this iteration
            continue;
        }
        
        generatedEffects.add(transitionData.effects);
        actions.add(transitionData.actionName);
        state_transitions.add(transitionData.stateTransition);
        
        if (verbose) {
            Logger.msg(name, "Action: " + transitionData.actionName);
            Logger.msg(name, "Next state: " + transitionData.nextState);
        }
    }
    
    if (verbose) {
        Logger.decDepth();
    }
}

private TransitionData generateTransition(Random r, int n, SetTerm currentState, 
                                        Set<Set<Term>> existingEffects) {
    int numChanges = r.nextInt(2) + 1;
    Set<Integer> changedLights = selectRandomLights(r, n, numChanges);
    
    Set<Term> effects = new LinkedHashSet<>();
    Set<Term> nextState = new LinkedHashSet<>();
    
    for ( int i = 1 ; i <= n ; i++ ) {
        Term lightVariable = Term.tuple(Term.sym("light"), Term.integer(i));
        
        if (changedLights.contains(i)) {
            Term currentValue = currentState.get(lightVariable);
            Term newValue = Term.bool(!currentValue.getBooleanValue());
            effects.add(Term.keyVal(lightVariable, newValue));
            nextState.add(Term.keyVal(lightVariable, newValue));
        } else {
            nextState.add(Term.keyVal(lightVariable, currentState.get(lightVariable)));
        }
    }
    
    if (effects.isEmpty() || existingEffects.contains(effects)) {
        return null;
    }
    
    Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
    Term stateTransition = Term.keyVal(
        Term.tuple(actionName, currentState), 
        Term.set(nextState)
    );
    
    return new TransitionData(effects, nextState, actionName, stateTransition);
}

private Set<Integer> selectRandomLights(Random r, int n, int numChanges) {
    Set<Integer> used = new HashSet<>();
    do {
        used.add(r.nextInt(n) + 1);
    } while (used.size() < numChanges); 
    return used;
}

private Term createResultTerm(List<Term> state_transitions, Set<Term> actions) {
    if (verbose) {
        Logger.msg(name, "Transitions: " + state_transitions.size());
        Logger.msg(name, "Actions: " + actions.size());
    }
    
    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(state_transitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}

private static class TransitionData {
    final Set<Term> effects;
    final Set<Term> nextState;
    final Term actionName;
    final Term stateTransition;
    
    TransitionData(Set<Term> effects, Set<Term> nextState, Term actionName, Term stateTransition) {
        this.effects = effects;
        this.nextState = nextState;
        this.actionName = actionName;
        this.stateTransition = stateTransition;
    }
}