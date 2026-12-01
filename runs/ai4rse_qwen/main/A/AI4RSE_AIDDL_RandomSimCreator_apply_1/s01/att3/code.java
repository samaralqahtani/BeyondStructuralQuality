public Term apply( Term args ) {
    Random r = new Random();
    int n = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> state_transitions = new ArrayList<Term>();
    
    StateGenerator generator = new StateGenerator(n);
    ComboIterator<Term> stateCombos = new ComboIterator<>(generator.createChoices());
    
    for ( List<Term> combo : stateCombos ) {
        processState(combo, n, r, actions, state_transitions);
    }
    
    logResults(state_transitions, actions);

    LockableList rList = new LockableList();
    rList.add(Term.keyVal(TransKey, Term.list(state_transitions)));
    rList.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(rList);
}

private void processState(List<Term> combo, int n, Random r, Set<Term> actions, List<Term> state_transitions) {
    StateProcessor processor = new StateProcessor(verbose, name);
    SetTerm currentState = processor.createCurrentState(combo);
    processor.logState(currentState);
    
    Set<Term> transitionsForState = new LinkedHashSet<>();
    int transitionCount = r.nextInt(3) + 1;
    for ( int j = 0 ; j < transitionCount ; j++ ) {
        generateTransition(currentState, n, r, actions, state_transitions, transitionsForState);
    }
    processor.decreaseLogDepth();
}

private void generateTransition(SetTerm currentState, int n, Random r, Set<Term> actions, 
                                List<Term> state_transitions, Set<Term> transitionsForState) {
    TransitionGenerator generator = new TransitionGenerator(n, r);
    TransitionResult result = generator.generateTransition(currentState);
    
    if (result.effects.isEmpty() || transitionsForState.contains(result.effects)) {
        return;
    }
    
    transitionsForState.add(result.effects);
    Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
    actions.add(actionName);
    state_transitions.add(Term.keyVal(Term.tuple(actionName, currentState), result.nextState));
    
    if ( verbose ) {
        Logger.msg(name, "Action: " + actionName);
        Logger.msg(name, "Next state: " + result.nextState);
    }
}

private void logResults(List<Term> state_transitions, Set<Term> actions) {
    if ( verbose ) {
        Logger.msg(name, "Transitions: "  + state_transitions.size());
        Logger.msg(name, "Actions:"  + actions.size());
    }
}

// Helper classes to encapsulate complex logic
private static class StateGenerator {
    private final int n;
    
    StateGenerator(int n) {
        this.n = n;
    }
    
    List<List<Term>> createChoices() {
        List<List<Term>> choices = new ArrayList<>();
        for ( int i = 0 ; i < n ; i++ ) {
            List<Term> stateChoice = Arrays.asList(Term.sym("true"), Term.sym("false"));
            choices.add(stateChoice);
        }
        return choices;
    }
}

private static class StateProcessor {
    private final boolean verbose;
    private final String name;
    
    StateProcessor(boolean verbose, String name) {
        this.verbose = verbose;
        this.name = name;
    }
    
    SetTerm createCurrentState(List<Term> combo) {
        Set<Term> stateSet = new HashSet<>();
        for ( int i = 1 ; i <= combo.size() ; i++ ) {
            stateSet.add(
                Term.keyVal(Term.tuple(Term.sym("light"), Term.integer(i)),
                           Term.bool(combo.get(i-1).equals(Term.sym("true")))));
        }
        return Term.set(stateSet);
    }
    
    void logState(SetTerm state) {
        if ( verbose ) {
            Logger.msg(name, "State: " + state);
            Logger.incDepth();
        }
    }
    
    void decreaseLogDepth() {
        if ( verbose ) {
            Logger.decDepth();
        }
    }
}

private static class TransitionResult {
    final SetTerm effects;
    final SetTerm nextState;
    
    TransitionResult(SetTerm effects, SetTerm nextState) {
        this.effects = effects;
        this.nextState = nextState;
    }
}

private static class TransitionGenerator {
    private final int n;
    private final Random random;
    
    TransitionGenerator(int n, Random random) {
        this.n = n;
        this.random = random;
    }
    
    TransitionResult generateTransition(SetTerm currentState) {
        Set<Term> effectsSet = new LinkedHashSet<>();
        Set<Term> nextStates = new LinkedHashSet<>();
        
        Set<Integer> changedIndices = selectChangedIndices();
        
        for ( int i = 1 ; i <= n ; i++ ) {
            Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
            
            if ( changedIndices.contains(i) ) {
                Term newValue = Term.bool(!currentState.get(variable).getBooleanValue());
                effectsSet.add(Term.keyVal(variable, newValue));
                nextStates.add(Term.keyVal(variable, newValue));
            } else {
                nextStates.add(Term.keyVal(variable, currentState.get(variable)));
            }
        }
        
        return new TransitionResult(Term.set(effectsSet), Term.set(nextStates));
    }
    
    private Set<Integer> selectChangedIndices() {
        int numChanges = random.nextInt(2) + 1;
        Set<Integer> used = new HashSet<>();
        do {
            used.add(random.nextInt(n) + 1);
        } while ( used.size() < numChanges ); 
        return used;
    }
}