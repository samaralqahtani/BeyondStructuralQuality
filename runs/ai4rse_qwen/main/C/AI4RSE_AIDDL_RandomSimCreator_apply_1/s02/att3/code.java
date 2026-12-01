public Term apply( Term args ) {
	Random r = new Random();
	int n = args.getIntValue();
	
	Set<Term> actions = new LinkedHashSet<>();
	List<Term> state_transitions = generateStateTransitions(n, r, actions);
	
	if ( verbose ) {
		Logger.msg(name, "Transitions: "  + state_transitions.size());
		Logger.msg(name, "Actions:"  + actions.size());
	}

	LockableList rList = new LockableList();
	rList.add(Term.keyVal(TransKey, Term.list(state_transitions)));
	rList.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(rList);
}

private List<Term> generateStateTransitions(int n, Random r, Set<Term> actions) {
	List<List<Term>> choices = createStateChoices(n);
	List<Term> state_transitions = new ArrayList<>();
	
	ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
	for ( List<Term> combo : stateCombos ) {
		SetTerm currentState = createCurrentState(combo);
		
		if ( verbose ) {
			Logger.msg(name, "State: " + currentState);
			Logger.incDepth();
		}
		
		generateTransitionsForState(n, r, actions, state_transitions, currentState);
		Logger.decDepth();
	}
	
	return state_transitions;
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

private SetTerm createCurrentState(List<Term> combo) {
	Set<Term> s_set = new HashSet<>();
	for ( int i = 1 ; i <= combo.size() ; i++ ) {
		s_set.add(
			Term.keyVal(Term.tuple(Term.sym("light"), Term.integer(i)),
					Term.bool(combo.get(i-1).equals(Term.sym("true")))));
	}
	return Term.set(s_set);
}

private void generateTransitionsForState(int n, Random r, Set<Term> actions, 
		List<Term> state_transitions, SetTerm currentState) {
	Set<Term> transitions_for_s = new LinkedHashSet<>();
	int transitionCount = r.nextInt(3) + 1;
	
	int generatedTransitions = 0;
	int attempts = 0;
	final int maxAttempts = transitionCount * 3; // Prevent infinite loops
	
	while (generatedTransitions < transitionCount && attempts < maxAttempts) {
		attempts++;
		if (processTransition(n, r, actions, state_transitions, currentState, transitions_for_s)) {
			generatedTransitions++;
		}
	}
}

private boolean processTransition(int n, Random r, Set<Term> actions, 
		List<Term> state_transitions, SetTerm currentState, Set<Term> transitions_for_s) {
	Set<Integer> used = selectRandomIndices(r, n);
	java.util.AbstractMap.SimpleEntry<Set<Term>, Set<Term>> effectsAndNextState = createNextStateAndEffects(n, currentState, used);
	Set<Term> effects_set = effectsAndNextState.getKey();
	Set<Term> next_state = effectsAndNextState.getValue();
	 
	if ( effects_set.isEmpty() ) {
		return false;
	}
	
	SetTerm effectsTerm = Term.set(effects_set);
	if ( transitions_for_s.contains(effectsTerm) ) {
		return false; // Skip this iteration instead of decrementing counter
	}
	
	Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
	actions.add(actionName);
	state_transitions.add(Term.keyVal(Term.tuple(actionName, currentState), Term.set(next_state)));
	transitions_for_s.add(effectsTerm);
	
	if ( verbose ) {
		Logger.msg(name, "Action: " + actionName);
		Logger.msg(name, "Next state: " + next_state);
	}
	
	return true;
}

private Set<Integer> selectRandomIndices(Random r, int n) {
	int numChanges = r.nextInt(2) + 1;
	Set<Integer> used = new HashSet<>();
	while ( used.size() < numChanges ) {
		used.add(r.nextInt(n) + 1);
	}
	return used;
}

private java.util.AbstractMap.SimpleEntry<Set<Term>, Set<Term>> createNextStateAndEffects(int n, SetTerm currentState, Set<Integer> used) {
	Set<Term> effects_set = new LinkedHashSet<>();
	Set<Term> next_state = new LinkedHashSet<>();
	
	for ( int i = 1 ; i <= n ; i++ ) {
		Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
		
		if ( used.contains(i) ) {
			boolean currentValue = currentState.get(variable).getBooleanValue();
			Term newValue = Term.bool(!currentValue);
			effects_set.add(Term.keyVal(variable, newValue));
			next_state.add(Term.keyVal(variable, newValue));
		} else {
			next_state.add(Term.keyVal(variable, currentState.get(variable)));
		}
	}
	
	return new java.util.AbstractMap.SimpleEntry<>(effects_set, next_state);
}