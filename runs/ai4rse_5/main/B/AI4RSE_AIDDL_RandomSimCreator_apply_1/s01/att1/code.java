public Term apply(Term args) {
	int lightCount = args.getIntValue();
	Random random = new Random();

	Set<Term> actions = new LinkedHashSet<>();
	List<Term> stateTransitions = new ArrayList<>();

	ComboIterator<Term> stateCombinations =
			new ComboIterator<>(createStateChoices(lightCount));

	for (List<Term> combination : stateCombinations) {
		SetTerm state = createState(combination);
		logState(state);

		addRandomTransitions(
				state,
				lightCount,
				random,
				actions,
				stateTransitions);

		if (verbose) {
			Logger.decDepth();
		}
	}

	logSummary(stateTransitions, actions);
	return createResult(stateTransitions, actions);
}

private List<List<Term>> createStateChoices(int lightCount) {
	List<List<Term>> choices = new ArrayList<>();

	for (int i = 0; i < lightCount; i++) {
		List<Term> stateChoice = new ArrayList<>();
		stateChoice.add(Term.sym("true"));
		stateChoice.add(Term.sym("false"));
		choices.add(stateChoice);
	}

	return choices;
}

private SetTerm createState(List<Term> combination) {
	Set<Term> state = new HashSet<>();
	Term trueTerm = Term.sym("true");

	for (int i = 0; i < combination.size(); i++) {
		Term variable = createLightVariable(i + 1);
		boolean value = combination.get(i).equals(trueTerm);
		state.add(Term.keyVal(variable, Term.bool(value)));
	}

	return Term.set(state);
}

private void addRandomTransitions(
		SetTerm state,
		int lightCount,
		Random random,
		Set<Term> actions,
		List<Term> stateTransitions) {

	int transitionCount = random.nextInt(3) + 1;

	for (int i = 0; i < transitionCount; i++) {
		Set<Integer> changedLights = selectChangedLights(lightCount, random);
		Set<Term> nextState = createNextState(state, lightCount, changedLights);

		Term actionName = Term.tuple(
				Term.sym("push"),
				Term.integer(random.nextInt(lightCount) + 1));

		actions.add(actionName);
		stateTransitions.add(
				Term.keyVal(
						Term.tuple(actionName, state),
						Term.set(nextState)));

		logTransition(actionName, nextState);
	}
}

private Set<Integer> selectChangedLights(int lightCount, Random random) {
	int changeCount = random.nextInt(2) + 1;
	Set<Integer> changedLights = new HashSet<>();

	do {
		changedLights.add(random.nextInt(lightCount) + 1);
	} while (changedLights.size() < changeCount);

	return changedLights;
}

private Set<Term> createNextState(
		SetTerm state,
		int lightCount,
		Set<Integer> changedLights) {

	Set<Term> nextState = new LinkedHashSet<>();

	for (int i = 1; i <= lightCount; i++) {
		Term variable = createLightVariable(i);
		Term currentValue = state.get(variable);
		Term nextValue = changedLights.contains(i)
				? Term.bool(!currentValue.getBooleanValue())
				: currentValue;

		nextState.add(Term.keyVal(variable, nextValue));
	}

	return nextState;
}

private Term createLightVariable(int index) {
	return Term.tuple(Term.sym("light"), Term.integer(index));
}

private void logState(SetTerm state) {
	if (verbose) {
		Logger.msg(name, "State: " + state);
		Logger.incDepth();
	}
}

private void logTransition(Term actionName, Set<Term> nextState) {
	if (verbose) {
		Logger.msg(name, "Action: " + actionName);
		Logger.msg(name, "Next state: " + nextState);
	}
}

private void logSummary(List<Term> stateTransitions, Set<Term> actions) {
	if (verbose) {
		Logger.msg(name, "Transitions: " + stateTransitions.size());
		Logger.msg(name, "Actions:" + actions.size());
	}
}

private Term createResult(List<Term> stateTransitions, Set<Term> actions) {
	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}