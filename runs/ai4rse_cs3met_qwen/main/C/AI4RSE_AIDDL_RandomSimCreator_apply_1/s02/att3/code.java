public Term apply(Term args) {
    Random r = new Random();
    int n = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<List<Term>> choices = createStateChoices(n);
    List<Term> stateTransitions = new ArrayList<>();
    
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
    for (List<Term> combo : stateCombos) {
        processState(combo, n, r, actions, stateTransitions);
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
    List<Term> stateChoice = Arrays.asList(Term.sym("true"), Term.sym("false"));
    
    for (int i = 0; i < n; i++) {
        choices.add(new ArrayList<>(stateChoice));
    }
    return choices;
}

private SetTerm createCurrentState(List<Term> combo) {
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

private void processState(List<Term> combo, int n, Random random, Set<Term> actions, 
                          List<Term> stateTransitions) {
    SetTerm currentState = createCurrentState(combo);
    
    if (verbose) {
        Logger.msg(name, "State: " + currentState);
        Logger.incDepth();
    }
    
    generateTransitionsForState(currentState, n, random, actions, stateTransitions);
    
    Logger.decDepth();
}

private void generateTransitionsForState(SetTerm currentState, int n, Random random, 
                                        Set<Term> actions, List<Term> stateTransitions) {
    int transitionCount = random.nextInt(3) + 1;
    
    for (int j = 0; j < transitionCount; j++) {
        Term transition = createTransition(currentState, n, random, actions);
        if (transition != null) {
            stateTransitions.add(transition);
        } else {
            j--; // Retry if invalid transition
        }
    }
}

private Term createTransition(SetTerm currentState, int n, Random random, Set<Term> actions) {
    Set<Term> effectsSet = new LinkedHashSet<>();
    Set<Term> nextState = new LinkedHashSet<>();
    Set<Integer> changedLights = selectRandomLights(n, random);
    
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
    
    if (effectsSet.isEmpty()) {
        return null; // Invalid transition
    }
    
    Term actionName = Term.tuple(Term.sym("push"), Term.integer(random.nextInt(n) + 1));
    
    if (actions.contains(actionName)) {
        return null; // Duplicate action
    }
    
    actions.add(actionName);
    
    if (verbose) {
        Logger.msg(name, "Action: " + actionName);
        Logger.msg(name, "Next state: " + nextState);
    }
    
    return Term.keyVal(Term.tuple(actionName, currentState), Term.set(nextState));
}

private Set<Integer> selectRandomLights(int n, Random random) {
    int numChanges = random.nextInt(2) + 1;
    Set<Integer> used = new HashSet<>();
    do {
        used.add(random.nextInt(n) + 1);
    } while (used.size() < numChanges);
    return used;
}