public Term apply( Term args ) {
	Random r = new Random();
	int n = args.getIntValue();
	
	Set<Term> actions = new LinkedHashSet<>();
	List<Term> state_transitions = new ArrayList<>();
	
	List<List<Term>> choices = createStateChoices(n);
	ComboIterator<Term> stateCombos = new ComboIterator<>(choices);
	
	processAllStates(r, n, stateCombos, actions, state_transitions);
	
	logResults(actions, state_transitions);

	LockableList rList = new LockableList();
	rList.add(Term.keyVal(TransKey, Term.list(state_transitions)));
	rList.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(rList);
}

private void processAllStates(Random r, int n, ComboIterator<Term> stateCombos, 
		Set<Term> actions, List<Term> state_transitions) {
	for ( List<Term> combo : stateCombos ) {
		SetTerm currentState = createCurrentState(combo);
		
		if (verbose) {
			Logger.msg(name, "State: " + currentState);
			Logger.incDepth();
		}
		
		generateTransitionsForState(r, n, currentState, actions, state_transitions);
		
		if (verbose) {
			Logger.decDepth();
		}
	}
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

private void generateTransitionsForState(Random r, int n, SetTerm currentState, 
		Set<Term> actions, List<Term> state_transitions) {
	
	Set<Term> transitionsForState = new LinkedHashSet<>();
	
	for (int j = 0; j < r.nextInt(3) + 1; j++) {
		Set<Integer> positionsToChange = selectRandomPositions(r, n);
		TransitionComponents components = buildTransition(currentState, positionsToChange, n);
		
		if (components.effectsSet.isEmpty() || transitionsForState.contains(components.effects)) {
			j--;
			continue;
		}
		
		transitionsForState.add(components.effects);
		Term actionName = createActionAndLog(r, n, components, currentState, actions, state_transitions);
		logActionDetails(actionName, components.nextState);
	}
}

private Set<Integer> selectRandomPositions(Random r, int n) {
	int numChanges = r.nextInt(2) + 1;
	Set<Integer> used = new HashSet<>();
	do {
		used.add(r.nextInt(n) + 1);
	} while (used.size() < numChanges);
	return used;
}

private TransitionComponents buildTransition(SetTerm currentState, Set<Integer> positionsToChange, int n) {
	Set<Term> effectsSet = new LinkedHashSet<>();
	Set<Term> nextState = new LinkedHashSet<>();
	
	for (int i = 1; i <= n; i++) {
		Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
		
		if (positionsToChange.contains(i)) {
			Term newValue = Term.bool(!currentState.get(variable).getBooleanValue());
			effectsSet.add(Term.keyVal(variable, newValue));
			nextState.add(Term.keyVal(variable, newValue));
		} else {
			nextState.add(Term.keyVal(variable, currentState.get(variable)));
		}
	}
	
	SetTerm effects = Term.set(effectsSet);
	return new TransitionComponents(effectsSet, nextState, effects);
}

private Term createActionAndLog(Random r, int n, TransitionComponents components,
		SetTerm currentState, Set<Term> actions, List<Term> state_transitions) {
	Term actionName = Term.tuple(Term.sym("push"), Term.integer(r.nextInt(n) + 1));
	actions.add(actionName);
	state_transitions.add(Term.keyVal(Term.tuple(actionName, currentState), Term.set(components.nextState)));
	return actionName;
}

private void logActionDetails(Term actionName, Set<Term> nextState) {
	if (verbose) {
		Logger.msg(name, "Action: " + actionName);
		Logger.msg(name, "Next state: " + nextState);
	}
}

private void logResults(Set<Term> actions, List<Term> state_transitions) {
	if (verbose) {
		Logger.msg(name, "Transitions: " + state_transitions.size());
		Logger.msg(name, "Actions:" + actions.size());
	}
}

private static class TransitionComponents {
	final Set<Term> effectsSet;
	final Set<Term> nextState;
	final SetTerm effects;
	
	TransitionComponents(Set<Term> effectsSet, Set<Term> nextState, SetTerm effects) {
		this.effectsSet = effectsSet;
		this.nextState = nextState;
		this.effects = effects;
	}
}