@Override
public Term apply(Term args) {
	int numberOfLights = args.getIntValue();
	Random random = new Random();
	Set<Term> actions = new LinkedHashSet<Term>();
	List<Term> transitions = new ArrayList<Term>();

	ComboIterator<Term> states =
			new ComboIterator<Term>(createStateChoices(numberOfLights));

	for (List<Term> values : states) {
		SetTerm state = createState(values);
		beginStateLog(state);
		try {
			createTransitions(state, numberOfLights, random, actions, transitions);
		} finally {
			endStateLog();
		}
	}

	log("Transitions: " + transitions.size());
	log("Actions: " + actions.size());
	return createResult(actions, transitions);
}

private List<List<Term>> createStateChoices(int numberOfLights) {
	List<Term> values = new ArrayList<Term>(2);
	values.add(Term.sym("true"));
	values.add(Term.sym("false"));

	List<List<Term>> choices = new ArrayList<List<Term>>(numberOfLights);
	for (int i = 0; i < numberOfLights; i++) {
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

private void createTransitions(
		SetTerm state,
		int numberOfLights,
		Random random,
		Set<Term> actions,
		List<Term> transitions) {

	int transitionCount = random.nextInt(3) + 1;
	for (int i = 0; i < transitionCount; i++) {
		boolean[] changedLights = selectChangedLights(numberOfLights, random);
		Set<Term> nextState = createNextState(state, changedLights);
		Term action = createAction(numberOfLights, random);

		actions.add(action);
		transitions.add(Term.keyVal(
				Term.tuple(action, state),
				Term.set(nextState)));

		log("Action: " + action);
		log("Next state: " + nextState);
	}
}

private boolean[] selectChangedLights(int numberOfLights, Random random) {
	boolean[] changedLights = new boolean[numberOfLights + 1];
	int changeCount = random.nextInt(Math.min(2, numberOfLights)) + 1;
	int first = random.nextInt(numberOfLights) + 1;

	changedLights[first] = true;
	if (changeCount == 2) {
		int offset = random.nextInt(numberOfLights - 1) + 1;
		int second = ((first - 1 + offset) % numberOfLights) + 1;
		changedLights[second] = true;
	}
	return changedLights;
}

private Set<Term> createNextState(SetTerm state, boolean[] changedLights) {
	Set<Term> nextState = new LinkedHashSet<Term>();

	for (int i = 1; i < changedLights.length; i++) {
		Term variable = createLightVariable(i);
		boolean currentValue = state.get(variable).getBooleanValue();
		nextState.add(Term.keyVal(
				variable,
				Term.bool(currentValue ^ changedLights[i])));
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

private void beginStateLog(SetTerm state) {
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

private void log(String message) {
	if (verbose) {
		Logger.msg(name, message);
	}
}

private Term createResult(Set<Term> actions, List<Term> transitions) {
	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(transitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}