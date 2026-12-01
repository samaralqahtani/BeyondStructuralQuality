@Override
public Term apply(Term args) {
	int numberOfLights = args.getIntValue();
	if (numberOfLights <= 0) {
		throw new IllegalArgumentException("Number of lights must be positive.");
	}

	Random random = new Random();
	Set<Term> actions = new LinkedHashSet<Term>();
	List<Term> stateTransitions = new ArrayList<Term>();

	for (List<Term> combination : new ComboIterator<Term>(createStateChoices(numberOfLights))) {
		SetTerm state = createState(combination);
		createTransitions(state, numberOfLights, random, actions, stateTransitions);
	}

	logSummary(actions, stateTransitions);
	return createResult(actions, stateTransitions);
}

private List<List<Term>> createStateChoices(int numberOfLights) {
	List<List<Term>> choices = new ArrayList<List<Term>>();
	Term trueValue = Term.sym("true");
	Term falseValue = Term.sym("false");

	for (int i = 0; i < numberOfLights; i++) {
		List<Term> stateChoice = new ArrayList<Term>();
		stateChoice.add(trueValue);
		stateChoice.add(falseValue);
		choices.add(stateChoice);
	}
	return choices;
}

private SetTerm createState(List<Term> combination) {
	Set<Term> state = new LinkedHashSet<Term>();
	Term trueValue = Term.sym("true");

	for (int i = 0; i < combination.size(); i++) {
		state.add(Term.keyVal(
				createLightVariable(i + 1),
				Term.bool(combination.get(i).equals(trueValue))));
	}
	return Term.set(state);
}

private void createTransitions(
		SetTerm state,
		int numberOfLights,
		Random random,
		Set<Term> actions,
		List<Term> stateTransitions) {

	logState(state);

	int transitionCount = random.nextInt(3) + 1;
	for (int i = 0; i < transitionCount; i++) {
		Set<Integer> changedLights = selectChangedLights(numberOfLights, random);
		Set<Term> nextState = createNextState(state, numberOfLights, changedLights);
		Term action = createAction(numberOfLights, random);

		actions.add(action);
		stateTransitions.add(Term.keyVal(
				Term.tuple(action, state),
				Term.set(nextState)));

		logTransition(action, nextState);
	}

	if (verbose) {
		Logger.decDepth();
	}
}

private Set<Integer> selectChangedLights(int numberOfLights, Random random) {
	int numberOfChanges = Math.min(random.nextInt(2) + 1, numberOfLights);
	Set<Integer> changedLights = new HashSet<Integer>();

	while (changedLights.size() < numberOfChanges) {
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
		boolean currentValue = state.get(variable).getBooleanValue();
		boolean nextValue = changedLights.contains(i) ? !currentValue : currentValue;
		nextState.add(Term.keyVal(variable, Term.bool(nextValue)));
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

private void logTransition(Term action, Set<Term> nextState) {
	if (verbose) {
		Logger.msg(name, "Action: " + action);
		Logger.msg(name, "Next state: " + nextState);
	}
}

private void logSummary(Set<Term> actions, List<Term> stateTransitions) {
	if (verbose) {
		Logger.msg(name, "Transitions: " + stateTransitions.size());
		Logger.msg(name, "Actions: " + actions.size());
	}
}

private Term createResult(Set<Term> actions, List<Term> stateTransitions) {
	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}