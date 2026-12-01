public Term apply(Term args) {
	int lightCount = args.getIntValue();
	if (lightCount <= 0) {
		throw new IllegalArgumentException("The number of lights must be positive.");
	}

	Random random = new Random();
	Set<Term> actions = new LinkedHashSet<>();
	List<Term> stateTransitions = new ArrayList<>();

	for (List<Term> combination : createStateCombinations(lightCount)) {
		SetTerm state = createState(combination);

		logState(state);
		addTransitions(state, lightCount, random, actions, stateTransitions);
		finishStateLogging();
	}

	logSummary(stateTransitions, actions);
	return createResult(stateTransitions, actions);
}

private ComboIterator<Term> createStateCombinations(int lightCount) {
	List<List<Term>> choices = new ArrayList<>();

	for (int i = 0; i < lightCount; i++) {
		List<Term> stateChoices = new ArrayList<>();
		stateChoices.add(Term.sym("true"));
		stateChoices.add(Term.sym("false"));
		choices.add(stateChoices);
	}

	return new ComboIterator<>(choices);
}

private SetTerm createState(List<Term> combination) {
	Set<Term> values = new HashSet<>();

	for (int index = 0; index < combination.size(); index++) {
		Term variable = createLightVariable(index + 1);
		boolean enabled = combination.get(index).equals(Term.sym("true"));
		values.add(Term.keyVal(variable, Term.bool(enabled)));
	}

	return Term.set(values);
}

private void addTransitions(
		SetTerm state,
		int lightCount,
		Random random,
		Set<Term> actions,
		List<Term> stateTransitions) {

	int transitionCount = random.nextInt(3) + 1;

	for (int i = 0; i < transitionCount; i++) {
		Set<Integer> changedLights = selectChangedLights(lightCount, random);
		Set<Term> nextState = createNextState(state, lightCount, changedLights);
		Term action = createAction(lightCount, random);

		actions.add(action);
		stateTransitions.add(
				Term.keyVal(Term.tuple(action, state), Term.set(nextState)));

		logTransition(action, nextState);
	}
}

private Set<Integer> selectChangedLights(int lightCount, Random random) {
	int maximumChanges = Math.min(2, lightCount);
	int changeCount = random.nextInt(maximumChanges) + 1;
	Set<Integer> changedLights = new HashSet<>();

	while (changedLights.size() < changeCount) {
		changedLights.add(random.nextInt(lightCount) + 1);
	}

	return changedLights;
}

private Set<Term> createNextState(
		SetTerm state,
		int lightCount,
		Set<Integer> changedLights) {

	Set<Term> nextState = new LinkedHashSet<>();

	for (int index = 1; index <= lightCount; index++) {
		Term variable = createLightVariable(index);
		boolean currentValue = state.get(variable).getBooleanValue();
		boolean nextValue = changedLights.contains(index)
				? !currentValue
				: currentValue;

		nextState.add(Term.keyVal(variable, Term.bool(nextValue)));
	}

	return nextState;
}

private Term createLightVariable(int index) {
	return Term.tuple(Term.sym("light"), Term.integer(index));
}

private Term createAction(int lightCount, Random random) {
	return Term.tuple(
			Term.sym("push"),
			Term.integer(random.nextInt(lightCount) + 1));
}

private void logState(SetTerm state) {
	if (!verbose) {
		return;
	}

	Logger.msg(name, "State: " + state);
	Logger.incDepth();
}

private void finishStateLogging() {
	if (verbose) {
		Logger.decDepth();
	}
}

private void logTransition(Term action, Set<Term> nextState) {
	if (!verbose) {
		return;
	}

	Logger.msg(name, "Action: " + action);
	Logger.msg(name, "Next state: " + nextState);
}

private void logSummary(List<Term> stateTransitions, Set<Term> actions) {
	if (!verbose) {
		return;
	}

	Logger.msg(name, "Transitions: " + stateTransitions.size());
	Logger.msg(name, "Actions: " + actions.size());
}

private Term createResult(
		List<Term> stateTransitions,
		Set<Term> actions) {

	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}