public Term apply( Term args ) {
	Random r = new Random();
	int n = args.getIntValue();
	
	Set<Term> actions = new LinkedHashSet<>();
	List<Term> state_transitions = new ArrayList<Term>();
	
	List<List<Term>> choices = createStateChoices(n);
	ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
	
	for ( List<Term> combo : stateCombos ) {
		SetTerm currentState = createCurrentState(combo);
		processStateTransitions(r, n, currentState, actions, state_transitions);
	}
	
	return createResult(state_transitions, actions);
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
	Set<Term> stateTerms = new HashSet<>();
	for ( int i = 1 ; i <= combo.size() ; i++ ) {
		Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
		Term value = Term.bool(combo.get(i-1).equals(Term.sym("true")));
		stateTerms.add(Term.keyVal(variable, value));
	}
	return Term.set(stateTerms);
}

private void processStateTransitions(Random r, int n, SetTerm currentState, 
		Set<Term> actions, List<Term> state_transitions) {
	
	if ( verbose ) {
		Logger.msg(name, "State: " + currentState);
		Logger.incDepth();
	}
	
	Set<SetTerm> processedEffects = new LinkedHashSet<>();
	int transitionCount = r.nextInt(3) + 1;
	
	for ( int j = 0 ; j < transitionCount ; j++ ) {
		TransitionResult result = generateTransitionData(r, n, currentState);
		
		if ( result.effectsSet.size() == 0 || processedEffects.contains(result.effectsSet) ) {
			j--;
			continue;
		}
		
		processedEffects.add(result.effectsSet);
		Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
		actions.add(actionName);
		
		Term transitionKey = Term.tuple(actionName, currentState);
		Term transitionValue = Term.set(result.nextState);
		state_transitions.add(Term.keyVal(transitionKey, transitionValue));
		
		if ( verbose ) {
			Logger.msg(name, "Action: " + actionName);
			Logger.msg(name, "Next state: " + result.nextState);
		}
	}
	
	if ( verbose ) {
		Logger.decDepth();
	}
}

private TransitionResult generateTransitionData(Random r, int n, SetTerm currentState) {
	Set<Term> effectsSet = new LinkedHashSet<>();
	Set<Term> nextState = new LinkedHashSet<>();
	Set<Integer> changedLights = selectRandomLights(r, n);
	
	for ( int i = 1; i <= n; i++ ) {
		Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
		
		if ( changedLights.contains(i) ) {
			Term currentValue = currentState.get(variable);
			Term newValue = Term.bool(!currentValue.getBooleanValue());
			effectsSet.add(Term.keyVal(variable, newValue));
			nextState.add(Term.keyVal(variable, newValue));
		} else {
			nextState.add(Term.keyVal(variable, currentState.get(variable)));
		}
	}
	
	return new TransitionResult(Term.set(effectsSet), nextState);
}

private Set<Integer> selectRandomLights(Random r, int n) {
	int numChanges = r.nextInt(2) + 1;
	Set<Integer> used = new HashSet<>();
	
	while (used.size() < numChanges) {
		used.add(r.nextInt(n) + 1);
	}
	
	return used;
}

private Term createResult(List<Term> state_transitions, Set<Term> actions) {
	if ( verbose ) {
		Logger.msg(name, "Transitions: " + state_transitions.size());
		Logger.msg(name, "Actions: " + actions.size());
	}
	
	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(state_transitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}

private static class TransitionResult {
	final SetTerm effectsSet;
	final Set<Term> nextState;
	
	TransitionResult(SetTerm effectsSet, Set<Term> nextState) {
		this.effectsSet = effectsSet;
		this.nextState = nextState;
	}
}