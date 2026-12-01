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
    
    logResults(actions, state_transitions);
    
    return createResult(actions, state_transitions);
}

private List<List<Term>> createStateChoices(int n) {
    List<List<Term>> choices = new ArrayList<>();
    for ( int i = 0 ; i < n ; i++ ) {
        List<Term> stateChoice = new ArrayList<>();
        stateChoice.add(Term.sym("true"));
        stateChoice.add(Term.sym("false"));
        choices.add(stateChoice);
    }
    return choices;
}

private void processStateCombination(List<Term> combo, int n, Random r, Set<Term> actions, List<Term> state_transitions) {
    SetTerm s = createSetTermFromCombo(combo);
    
    if ( verbose ) {
        Logger.msg(name, "State: " + s);
        Logger.incDepth();
    }
    
    generateTransitionsForState(s, n, r, actions, state_transitions);
    Logger.decDepth();
}

private SetTerm createSetTermFromCombo(List<Term> combo) {
    Set<Term> s_set = new HashSet<>();
    for ( int i = 1 ; i <= combo.size() ; i++ ) {
        s_set.add(
                Term.keyVal(Term.tuple(Term.sym("light"), Term.integer(i)),
                        Term.bool(combo.get(i-1).equals(Term.sym("true")))));
    }
    return Term.set(s_set);
}

private void generateTransitionsForState(SetTerm s, int n, Random r, Set<Term> actions, List<Term> state_transitions) {
    Set<Term> transitions_for_s = new LinkedHashSet<>();
    int transitionCount = r.nextInt(3) + 1;
    
    for ( int j = 0 ; j < transitionCount ; j++ ) {
        TransitionData data = generateTransitionData(s, n, r);
        
        if (data.effects_set.isEmpty() || transitions_for_s.contains(Term.set(data.effects_set))) {
            j--; // Retry this iteration
            continue;
        }
        
        Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
        actions.add(actionName);
        state_transitions.add(Term.keyVal(Term.tuple(actionName, s), Term.set(data.s_next)));
        transitions_for_s.add(Term.set(data.effects_set));
        
        logTransitionDetails(actionName, data.s_next);
    }
}

private TransitionData generateTransitionData(SetTerm s, int n, Random r) {
    Set<Term> effects_set = new LinkedHashSet<>();
    Set<Term> s_next = new LinkedHashSet<>();
    
    int numChanges = r.nextInt(2) + 1;
    Set<Integer> used = generateUsedIndices(r, n, numChanges);
    
    createEffectsAndNextState(s, n, effects_set, s_next, used);
    
    return new TransitionData(effects_set, s_next);
}

private Set<Integer> generateUsedIndices(Random r, int n, int numChanges) {
    Set<Integer> used = new HashSet<>();
    do {
        used.add(r.nextInt(n) + 1);
    } while ( used.size() < numChanges ); 
    return used;
}

private void createEffectsAndNextState(SetTerm s, int n, Set<Term> effects_set, Set<Term> s_next, Set<Integer> used) {
    for ( int i = 1 ; i <= n ; i++ ) {
        Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
        
        if ( used.contains(i) ) {
            Term newValue = Term.bool(!s.get(variable).getBooleanValue());
            effects_set.add(Term.keyVal(variable, newValue));
            s_next.add(Term.keyVal(variable, newValue));
        } else {
            s_next.add(Term.keyVal(variable, s.get(variable)));
        }
    }
}

private void logTransitionDetails(Term actionName, Set<Term> s_next) {
    if ( verbose ) {
        Logger.msg(name, "Action: " + actionName);
        Logger.msg(name, "Next state: " + s_next);
    }
}

private void logResults(Set<Term> actions, List<Term> state_transitions) {
    if ( verbose ) {
        Logger.msg(name, "Transitions: " + state_transitions.size());
        Logger.msg(name, "Actions: " + actions.size());
    }
}

private Term createResult(Set<Term> actions, List<Term> state_transitions) {
    LockableList rList = new LockableList();
    rList.add(Term.keyVal(TransKey, Term.list(state_transitions)));
    rList.add(Term.keyVal(ActionsKey, Term.set(actions)));
    return Term.list(rList);
}

private static class TransitionData {
    final Set<Term> effects_set;
    final Set<Term> s_next;
    
    TransitionData(Set<Term> effects_set, Set<Term> s_next) {
        this.effects_set = effects_set;
        this.s_next = s_next;
    }
}