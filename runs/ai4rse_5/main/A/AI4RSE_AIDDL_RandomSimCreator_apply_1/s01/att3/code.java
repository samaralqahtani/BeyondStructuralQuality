public Term apply(Term args) {
	int lightCount = requirePositiveLightCount(args);
	Random random = new Random();

	Set<Term> actions = new LinkedHashSet<>();
	List<Term> transitions = new ArrayList<>();

	for (List<Term> combination : new ComboIterator<Term>(createChoices(lightCount))) {
		SetTerm state = createState(combination);
		logState(state);

		generateTransitions(state, lightCount, random, actions, transitions);

		finishStateLogging();
	}

	logSummary(transitions.size(), actions.size());
	return createResult(actions, transitions);
}

private int requirePositiveLightCount(Term args) {
	int lightCount = args.getIntValue();
	if (lightCount <= 0) {
		throw new IllegalArgumentException("Light count must be positive");
	}
	return lightCount;
}

private List<List<Term>> createChoices(int lightCount) {
	List<List<Term>> choices = new ArrayList<>();
	for (int i = 0; i < lightCount; i++) {
		List<Term> values = new ArrayList<>();
		values.add(Term.sym("true"));
		values.add(Term.sym("false"));
		choices.add(values);
	}
	return choices;
}

private SetTerm createState(List<Term> combination) {
	Set<Term> values = new LinkedHashSet<>();
	Term trueValue = Term.sym("true");

	for (int index = 0; index < combination.size(); index++) {
		Term variable = createLightVariable(index + 1);
		boolean enabled = trueValue.equals(combination.get(index));
		values.add(Term.keyVal(variable, Term.bool(enabled)));
	}

	return Term.set(values);
}

private void generateTransitions(
		SetTerm state,
		int lightCount,
		Random random,
		Set<Term> actions,
		List<Term> transitions) {

	int transitionCount = random.nextInt(3) + 1;
	for (int i = 0; i < transitionCount; i++) {
		boolean[] changedLights = selectChangedLights(lightCount, random);
		Set<Term> nextState = createNextState(state, changedLights);

		Term action = createAction(lightCount, random);
		actions.add(action);
		transitions.add(createTransition(action, state, nextState));

		logTransition(action, nextState);
	}
}

private boolean[] selectChangedLights(int lightCount, Random random) {
	boolean[] changed = new boolean[lightCount + 1];
	int requiredChanges = random.nextInt(Math.min(2, lightCount)) + 1;
	int selectedChanges = 0;

	while (selectedChanges < requiredChanges) {
		int index = random.nextInt(lightCount) + 1;
		if (!changed[index]) {
			changed[index] = true;
			selectedChanges++;
		}
	}

	return changed;
}

private Set<Term> createNextState(SetTerm state, boolean[] changedLights) {
	Set<Term> nextState = new LinkedHashSet<>();

	for (int index = 1; index < changedLights.length; index++) {
		Term variable = createLightVariable(index);
		boolean currentValue = state.get(variable).getBooleanValue();
		boolean nextValue = changedLights[index] ? !currentValue : currentValue;
		nextState.add(Term.keyVal(variable, Term.bool(nextValue)));
	}

	return nextState;
}

private Term createLightVariable(int index) {
	return Term.tuple(Term.sym("light"), Term.integer(index));
}

private Term createAction(int lightCount, Random random) {
	int light = random.nextInt(lightCount) + 1;
	return Term.tuple(Term.sym("push"), Term.integer(light));
}

private Term createTransition(Term action, SetTerm state, Set<Term> nextState) {
	return Term.keyVal(
			Term.tuple(action, state),
			Term.set(nextState));
}

private void logState(SetTerm state) {
	if (verbose) {
		Logger.msg(name, "State: " + state);
		Logger.incDepth();
	}
}

private void logTransition(Term action, Set<Term> nextState) {
	if (verbose) {
		Logger.msg(name, "Action: " + action);
		Logger.msg(name, "Next state: " + nextState);
	}
}

private void finishStateLogging() {
	if (verbose) {
		Logger.decDepth();
	}
}

private void logSummary(int transitionCount, int actionCount) {
	if (verbose) {
		Logger.msg(name, "Transitions: " + transitionCount);
		Logger.msg(name, "Actions: " + actionCount);
	}
}

private Term createResult(Set<Term> actions, List<Term> transitions) {
	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(transitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}