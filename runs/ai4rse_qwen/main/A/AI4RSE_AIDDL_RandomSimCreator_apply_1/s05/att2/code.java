public Term apply(Term args) {
    Random r = new Random();
    int n = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = createBooleanChoices(n);
    List<Term> state_transitions = new ArrayList<>();
    
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
    for (List<Term> combo : stateCombos) {
        processStateCombo(r, n, combo, actions, state_transitions);
    }
    
    return buildResult(actions, state_transitions);
}

private List<List<Term>> createBooleanChoices(int n) {
    List<List<Term>> choices = new ArrayList<>();
    for (int i = 0; i < n; i++) {
        List<Term> stateChoice = Arrays.asList(Term.sym("true"), Term.sym("false"));
        choices.add(new ArrayList<>(stateChoice));
    }
    return choices;
}

private void processStateCombo(Random r, int n, List<Term> combo, Set<Term> actions, List<Term> state_transitions) {
    SetTerm state = createStateFromCombo(combo);
    
    if (verbose) {
        Logger.msg(name, "State: " + state);
        Logger.incDepth();
    }
    
    generateStateTransitions(r, n, state, actions, state_transitions);
    
    if (verbose) {
        Logger.decDepth();
    }
}

private SetTerm createStateFromCombo(List<Term> combo) {
    Set<Term> stateTerms = new HashSet<>();
    for (int i = 1; i <= combo.size(); i++) {
        boolean isTrue = combo.get(i-1).equals(Term.sym("true"));
        Term key = Term.tuple(Term.sym("light"), Term.integer(i));
        stateTerms.add(Term.keyVal(key, Term.bool(isTrue)));
    }
    return Term.set(stateTerms);
}

private void generateStateTransitions(Random r, int n, SetTerm state, Set<Term> actions, List<Term> state_transitions) {
    Set<Term> generatedTransitions = new LinkedHashSet<>();
    int transitionCount = r.nextInt(3) + 1;
    
    for (int j = 0; j < transitionCount; j++) {
        TransitionData data = createTransitionData(r, n, state);
        
        if (data.effects.isEmpty() || generatedTransitions.contains(data.effects)) {
            j--; // Retry this iteration
            continue;
        }
        
        generatedTransitions.add(data.effects);
        Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
        actions.add(actionName);
        
        Term transition = Term.keyVal(
            Term.tuple(actionName, state), 
            Term.set(data.nextState)
        );
        state_transitions.add(transition);
        
        logTransitionDetails(actionName, data.nextState);
    }
}

private TransitionData createTransitionData(Random r, int n, SetTerm state) {
    Set<Term> effects = new LinkedHashSet<>();
    Set<Term> nextState = new LinkedHashSet<>();
    
    // Determine which lights to change
    int numChanges = r.nextInt(2) + 1;
    Set<Integer> lightsToChange = selectLightsToChange(r, n, numChanges);
    
    // Process each light
    for (int i = 1; i <= n; i++) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        if (lightsToChange.contains(i)) {
            Term newValue = Term.bool(!state.get(variable).getBooleanValue());
            effects.add(Term.keyVal(variable, newValue));
            nextState.add(Term.keyVal(variable, newValue));
        } else {
            nextState.add(Term.keyVal(variable, state.get(variable)));
        }
    }
    
    return new TransitionData(Term.set(effects), nextState);
}

private Set<Integer> selectLightsToChange(Random r, int n, int numChanges) {
    Set<Integer> lightsToChange = new HashSet<>();
    while (lightsToChange.size() < numChanges) {
        lightsToChange.add(r.nextInt(n) + 1);
    }
    return lightsToChange;
}

private void logTransitionDetails(Term actionName, Set<Term> nextState) {
    if (verbose) {
        Logger.msg(name, "Action: " + actionName);
        Logger.msg(name, "Next state: " + nextState);
    }
}

private Term buildResult(Set<Term> actions, List<Term> state_transitions) {
    if (verbose) {
        Logger.msg(name, "Transitions: " + state_transitions.size());
        Logger.msg(name, "Actions: " + actions.size());
    }
    
    LockableList result = new LockableList();
    result.add(Term.keyVal(TransKey, Term.list(state_transitions)));
    result.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(result);
}

// Helper class to encapsulate transition data
private static class TransitionData {
    final SetTerm effects;
    final Set<Term> nextState;
    
    TransitionData(SetTerm effects, Set<Term> nextState) {
        this.effects = effects;
        this.nextState = nextState;
    }
}