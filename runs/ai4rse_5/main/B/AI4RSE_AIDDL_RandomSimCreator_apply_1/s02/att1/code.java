public Term apply(Term args) {
	Random random = new Random();
	int lightCount = args.getIntValue();

	Set<Term> actions = new LinkedHashSet<Term>();
	List<Term> stateTransitions = new ArrayList<Term>();

	for (List<Term> combination : new ComboIterator<Term>(createStateChoices(lightCount))) {
		SetTerm state = createState(combination);

		if (verbose) {
			Logger.msg(name, "State: " + state);
			Logger.incDepth();
		}

		createTransitions(state, lightCount, random, actions, stateTransitions);

		if (verbose) {
			Logger.decDepth();
		}
	}

	if (verbose) {
		Logger.msg(name, "Transitions: " + stateTransitions.size());
		Logger.msg(name, "Actions: " + actions.size());
	}

	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}

private List<List<Term>> createStateChoices(int lightCount) {
	List<List<Term>> choices = new ArrayList<List<Term>>();
	Term trueValue = Term.sym("true");
	Term falseValue = Term.sym("false");

	for (int i = 0; i < lightCount; i++) {
		List<Term> stateChoice = new ArrayList<Term>();
		stateChoice.add(trueValue);
		stateChoice.add(falseValue);
		choices.add(stateChoice);
	}
	return choices;
}

private SetTerm createState(List<Term> combination) {
	Set<Term> values = new HashSet<Term>();
	Term trueValue = Term.sym("true");

	for (int i = 0; i < combination.size(); i++) {
		Term variable = createLightVariable(i + 1);
		boolean value = combination.get(i).equals(trueValue);
		values.add(Term.keyVal(variable, Term.bool(value)));
	}
	return Term.set(values);
}

private void createTransitions(
		SetTerm state,
		int lightCount,
		Random random,
		Set<Term> actions,
		List<Term> stateTransitions) {

	List<Set<Integer>> changes = createPossibleChanges(lightCount);
	int transitionCount = Math.min(random.nextInt(3) + 1, changes.size());

	for (int i = 0; i < transitionCount; i++) {
		Set<Integer> selectedChanges = changes.remove(random.nextInt(changes.size()));
		addTransition(state, lightCount, selectedChanges, random, actions, stateTransitions);
	}
}

private List<Set<Integer>> createPossibleChanges(int lightCount) {
	List<Set<Integer>> changes = new ArrayList<Set<Integer>>();

	for (int first = 1; first <= lightCount; first++) {
		Set<Integer> singleChange = new HashSet<Integer>();
		singleChange.add(first);
		changes.add(singleChange);

		for (int second = first + 1; second <= lightCount; second++) {
			Set<Integer> doubleChange = new HashSet<Integer>();
			doubleChange.add(first);
			doubleChange.add(second);
			changes.add(doubleChange);
		}
	}
	return changes;
}

private void addTransition(
		SetTerm state,
		int lightCount,
		Set<Integer> changedLights,
		Random random,
		Set<Term> actions,
		List<Term> stateTransitions) {

	Set<Term> nextState = new LinkedHashSet<Term>();

	for (int i = 1; i <= lightCount; i++) {
		Term variable = createLightVariable(i);
		boolean currentValue = state.get(variable).getBooleanValue();
		boolean nextValue = changedLights.contains(i) ? !currentValue : currentValue;
		nextState.add(Term.keyVal(variable, Term.bool(nextValue)));
	}

	Term action = Term.tuple(
			Term.sym("push"),
			Term.integer(random.nextInt(lightCount) + 1));

	actions.add(action);
	stateTransitions.add(
			Term.keyVal(Term.tuple(action, state), Term.set(nextState)));

	if (verbose) {
		Logger.msg(name, "Action: " + action);
		Logger.msg(name, "Next state: " + nextState);
	}
}

private Term createLightVariable(int index) {
	return Term.tuple(Term.sym("light"), Term.integer(index));
}