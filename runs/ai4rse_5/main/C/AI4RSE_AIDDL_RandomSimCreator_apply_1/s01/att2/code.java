@Override
public Term apply(Term args) {
	int numberOfLights = args.getIntValue();
	Random random = new Random();
	Set<Term> actions = new LinkedHashSet<Term>();
	List<Term> transitions = new ArrayList<Term>();

	ComboIterator<Term> states =
			new ComboIterator<Term>(createStateChoices(numberOfLights));

	for (List<Term> values : states) {
		addTransitions(
				createState(values),
				numberOfLights,
				random,
				actions,
				transitions);
	}

	logSummary(actions.size(), transitions.size());
	return createResult(actions, transitions);
}

private List<List<Term>> createStateChoices(int numberOfLights) {
	List<List<Term>> choices = new ArrayList<List<Term>>();
	Term trueValue = Term.sym("true");
	Term falseValue = Term.sym("false");

	for (int i = 0; i < numberOfLights; i++) {
		List<Term> values = new ArrayList<Term>(2);
		values.add(trueValue);
		values.add(falseValue);
		choices.add(values);
	}
	return choices;
}

private SetTerm createState(List<Term> values) {
	Set<Term> state = new LinkedHashSet<Term>();
	Term trueValue = Term.sym("true");

	for (int i = 0; i < values.size(); i++) {
		state.add(Term.keyVal(
				createLightVariable(i + 1),
				Term.bool(trueValue.equals(values.get(i)))));
	}
	return Term.set(state);
}

private void addTransitions(
		SetTerm state,
		int numberOfLights,
		Random random,
		Set<Term> actions,
		List<Term> transitions) {

	logState(state);

	int transitionCount = random.nextInt(3) + 1;
	for (int i = 0; i < transitionCount; i++) {
		addTransition(state, numberOfLights, random, actions, transitions);
	}

	endStateLog();
}

private void addTransition(
		SetTerm state,
		int numberOfLights,
		Random random,
		Set<Term> actions,
		List<Term> transitions) {

	Set<Integer> changedLights = selectChangedLights(numberOfLights, random);
	Set<Term> nextState = createNextState(state, numberOfLights, changedLights);
	Term action = createAction(numberOfLights, random);

	actions.add(action);
	transitions.add(Term.keyVal(
			Term.tuple(action, state),
			Term.set(nextState)));

	logTransition(action, nextState);
}

private Set<Integer> selectChangedLights(int numberOfLights, Random random) {
	Set<Integer> changedLights = new HashSet<Integer>();
	int changeCount = Math.min(random.nextInt(2) + 1, numberOfLights);

	while (changedLights.size() < changeCount) {
		changedLights.add(random.nextInt(numberOfLights) + 1);
	}
	return changedLights;
}

private Set<Term> createNextState(
		SetTerm state,
		int numberOfLights,
		Set<Integer> changedLights) {

	Set<Term> nextState = new LinkedHashSet<Term>();

	for (int i = 1; i <= numberOfLights; i++) {
		Term variable = createLightVariable(i);
		boolean value = state.get(variable).getBooleanValue();

		nextState.add(Term.keyVal(
				variable,
				Term.bool(changedLights.contains(i) ? !value : value)));
	}
	return nextState;
}

private Term createLightVariable(int index) {
	return Term.tuple(Term.sym("light"), Term.integer(index));
}

private Term createAction(int numberOfLights, Random random) {
	return Term.tuple(
			Term.sym("push"),
			Term.integer(random.nextInt(numberOfLights) + 1));
}

private void logState(SetTerm state) {
	if (verbose) {
		Logger.msg(name, "State: " + state);
		Logger.incDepth();
	}
}

private void endStateLog() {
	if (verbose) {
		Logger.decDepth();
	}
}

private void logTransition(Term action, Set<Term> nextState) {
	if (verbose) {
		Logger.msg(name, "Action: " + action);
		Logger.msg(name, "Next state: " + nextState);
	}
}

private void logSummary(int actionCount, int transitionCount) {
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