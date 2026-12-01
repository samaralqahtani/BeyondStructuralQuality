public Term apply( Term args ) {
    Random r = new Random();
    int n = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> state_transitions = new ArrayList<Term>();
    
    List<List<Term>> choices = createStateChoices(n);
    generateAllStateTransitions(r, n, choices, actions, state_transitions);
    
    logSummary(state_transitions, actions);
    return createResultTerm(actions, state_transitions);
}

private List<List<Term>> createStateChoices(int n) {
    List<List<Term>> choices = new ArrayList<>();
    for (int i = 0; i < n; i++) {
        List<Term> stateChoice = Arrays.asList(Term.sym("true"), Term.sym("false"));
        choices.add(stateChoice);
    }
    return choices;
}

private void generateAllStateTransitions(Random r, int n, List<List<Term>> choices, 
        Set<Term> actions, List<Term> state_transitions) {
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
    for (List<Term> combo : stateCombos) {
        SetTerm currentState = createStateFromCombo(combo);
        processStateTransitions(r, n, currentState, actions, state_transitions);
    }
}

private SetTerm createStateFromCombo(List<Term> combo) {
    Set<Term> stateTerms = new HashSet<>();
    for (int i = 1; i <= combo.size(); i++) {
        Term lightValue = Term.bool(combo.get(i-1).equals(Term.sym("true")));
        Term lightKey = Term.tuple(Term.sym("light"), Term.integer(i));
        stateTerms.add(Term.keyVal(lightKey, lightValue));
    }
    return Term.set(stateTerms);
}

private void processStateTransitions(Random r, int n, SetTerm currentState, 
        Set<Term> actions, List<Term> state_transitions) {
    
    if (verbose) {
        Logger.msg(name, "State: " + currentState);
        Logger.incDepth();
    }
    
    Set<Term> generatedTransitions = new LinkedHashSet<>();
    int transitionCount = r.nextInt(3) + 1;
    
    for (int j = 0; j < transitionCount; j++) {
        TransitionData transitionData = generateTransitionData(r, n, currentState);
        
        if (transitionData.effects.isEmpty() || 
            generatedTransitions.contains(transitionData.effects)) {
            j--; // Retry generation
            continue;
        }
        
        generatedTransitions.add(transitionData.effects);
        Term actionName = createActionName(r, n);
        actions.add(actionName);
        
        Term transitionEntry = Term.keyVal(
            Term.tuple(actionName, currentState), 
            transitionData.nextState
        );
        state_transitions.add(transitionEntry);
        
        logTransitionDetails(actionName, transitionData.nextState);
    }
    
    if (verbose) {
        Logger.decDepth();
    }
}

private static class TransitionData {
    final Set<Term> effects;
    final SetTerm nextState;
    
    TransitionData(Set<Term> effects, SetTerm nextState) {
        this.effects = effects;
        this.nextState = nextState;
    }
}

private TransitionData generateTransitionData(Random r, int n, SetTerm currentState) {
    Set<Term> effectsSet = new LinkedHashSet<>();
    Set<Term> nextStateSet = new LinkedHashSet<>();
    
    Set<Integer> lightsToChange = selectRandomLights(r, n);
    
    for (int i = 1; i <= n; i++) {
        Term lightVariable = Term.tuple(Term.sym("light"), Term.integer(i));
        Term currentValue = currentState.get(lightVariable);
        
        if (currentValue == null) continue;
        
        if (lightsToChange.contains(i)) {
            Term toggledValue = Term.bool(!currentValue.getBooleanValue());
            Term effectTerm = Term.keyVal(lightVariable, toggledValue);
            effectsSet.add(effectTerm);
            nextStateSet.add(effectTerm);
        } else {
            nextStateSet.add(Term.keyVal(lightVariable, currentValue));
        }
    }
    
    return new TransitionData(effectsSet, Term.set(nextStateSet));
}

private Set<Integer> selectRandomLights(Random r, int n) {
    int numChanges = r.nextInt(2) + 1;
    Set<Integer> used = new HashSet<>();
    while (used.size() < numChanges) {
        used.add(r.nextInt(n) + 1);
    }
    return used;
}

private Term createActionName(Random r, int n) {
    return Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
}

private void logTransitionDetails(Term actionName, SetTerm nextState) {
    if (verbose) {
        Logger.msg(name, "Action: " + actionName);
        Logger.msg(name, "Next state: " + nextState);
    }
}

private void logSummary(List<Term> state_transitions, Set<Term> actions) {
    if (verbose) {
        Logger.msg(name, "Transitions: " + state_transitions.size());
        Logger.msg(name, "Actions: " + actions.size());
    }
}

private Term createResultTerm(Set<Term> actions, List<Term> state_transitions) {
    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(state_transitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}