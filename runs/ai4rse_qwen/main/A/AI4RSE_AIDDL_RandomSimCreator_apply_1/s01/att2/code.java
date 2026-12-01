public Term apply( Term args ) {
    Random r = new Random();
    int n = args.getIntValue();
    
    Set<Term> actions = new LinkedHashSet<>();
    List<Term> state_transitions = new ArrayList<Term>();
    
    List<List<Term>> choices = createStateChoices(n);
    ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
    
    for ( List<Term> combo : stateCombos ) {
        processStateCombination(combo, n, r, actions, state_transitions);
    }
    
    logResults(state_transitions, actions);

    LockableList rList = new LockableList();
    rList.add(Term.keyVal(TransKey, Term.list(state_transitions)));
    rList.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(rList);
}

private List<List<Term>> createStateChoices(int n) {
    List<List<Term>> choices = new ArrayList<List<Term>>();
    for ( int i = 0 ; i < n ; i++ ) {
        List<Term> stateChoice = new ArrayList<Term>();
        stateChoice.add(Term.sym("true"));
        stateChoice.add(Term.sym("false"));
        choices.add(stateChoice);
    }
    return choices;
}

private void processStateCombination(List<Term> combo, int n, Random r, Set<Term> actions, List<Term> state_transitions) {
    SetTerm s = createCurrentState(combo);
    
    if ( verbose ) {
        Logger.msg(name, "State: " + s);
        Logger.incDepth();
    }
    
    Set<Term> transitions_for_s = new LinkedHashSet<>();
    int transitionCount = r.nextInt(3) + 1;
    for ( int j = 0 ; j < transitionCount ; j++ ) {
        processTransition(s, n, r, actions, state_transitions, transitions_for_s);
    }
    Logger.decDepth();
}

private SetTerm createCurrentState(List<Term> combo) {
    Set<Term> s_set = new HashSet<>();
    for ( int i = 1 ; i <= combo.size() ; i++ ) {
        s_set.add(
                Term.keyVal(Term.tuple(Term.sym("light"), Term.integer(i)),
                        Term.bool(combo.get(i-1).equals(Term.sym("true")))));
    }
    return Term.set(s_set);
}

private void processTransition(SetTerm s, int n, Random r, Set<Term> actions, List<Term> state_transitions, Set<Term> transitions_for_s) {
    Set<Term> effects_set = new LinkedHashSet<Term>();
    Set<Term> s_next = new LinkedHashSet<>();
    
    Set<Integer> used = generateUsedIndices(n, r);
    
    for ( int i = 1 ; i <= n ; i++ ) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        
        if ( used.contains(i) ) {
            effects_set.add(Term.keyVal(variable, Term.bool(! s.get(variable).getBooleanValue() )));
            s_next.add(Term.keyVal(variable, Term.bool(! s.get(variable).getBooleanValue() )));
        } else {
            s_next.add(Term.keyVal(variable, s.get(variable)));
        }
    }
     
    SetTerm effects = Term.set(effects_set);
    
    if ( effects_set.isEmpty() || transitions_for_s.contains(effects) ) {
        return;
    }
    
    Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) +1));
    actions.add(actionName);
    state_transitions.add(Term.keyVal(Term.tuple(actionName, s), Term.set(s_next)));
    
    if ( verbose ) {
        Logger.msg(name, "Action: " + actionName);
        Logger.msg(name, "Next state: " + s_next);
    }
}

private Set<Integer> generateUsedIndices(int n, Random r) {
    int numChanges = r.nextInt(2) + 1;
    Set<Integer> used = new HashSet<>();
    do {
        used.add(r.nextInt(n) + 1);
    } while ( used.size() < numChanges ); 
    return used;
}

private void logResults(List<Term> state_transitions, Set<Term> actions) {
    if ( verbose ) {
        Logger.msg(name, "Transitions: "  + state_transitions.size());
        Logger.msg(name, "Actions:"  + actions.size());
    }
}