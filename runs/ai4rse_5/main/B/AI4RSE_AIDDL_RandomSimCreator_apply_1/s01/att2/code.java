public Term apply(Term args) {
	int lightCount = args.getIntValue();
	Random random = new Random();
	Set<Term> actions = new LinkedHashSet<Term>();
	List<Term> transitions = new ArrayList<Term>();

	ComboIterator<Term> combinations =
			new ComboIterator<Term>(createStateChoices(lightCount));

	for (List<Term> combination : combinations) {
		SetTerm state = createState(combination);
		processState(state, lightCount, random, actions, transitions);
	}

	log("Transitions: " + transitions.size());
	log("Actions: " + actions.size());
	return createResult(transitions, actions);
}

private List<List<Term>> createStateChoices(int lightCount) {
	List<List<Term>> choices = new ArrayList<List<Term>>();

	for (int i = 0; i < lightCount; i++) {
		List<Term> values = new ArrayList<Term>();
		values.add(Term.sym("true"));
		values.add(Term.sym("false"));
		choices.add(values);
	}

	return choices;
}

private SetTerm createState(List<Term> combination) {
	Set<Term> values = new HashSet<Term>();
	Term trueValue = Term.sym("true");

	for (int i = 0; i < combination.size(); i++) {
		values.add(Term.keyVal(
				createLightVariable(i + 1),
				Term.bool(trueValue.equals(combination.get(i)))));
	}

	return Term.set(values);
}

private void processState(
		SetTerm state,
		int lightCount,
		Random random,
		Set<Term> actions,
		List<Term> transitions) {

	if (!verbose) {
		addTransitions(state, lightCount, random, actions, transitions);
		return;
	}

	Logger.msg(name, "State: " + state);
	Logger.incDepth();
	try {
		addTransitions(state, lightCount, random, actions, transitions);
	} finally {
		Logger.decDepth();
	}
}

private void addTransitions(
		SetTerm state,
		int lightCount,
		Random random,
		Set<Term> actions,
		List<Term> transitions) {

	int transitionCount = random.nextInt(3) + 1;

	for (int i = 0; i < transitionCount; i++) {
		Set<Integer> changedLights = selectChangedLights(lightCount, random);
		Set<Term> nextState =
				createNextState(state, lightCount, changedLights);
		Term action = createAction(lightCount, random);

		actions.add(action);
		transitions.add(Term.keyVal(
				Term.tuple(action, state),
				Term.set(nextState)));

		log("Action: " + action);
		log("Next state: " + nextState);
	}
}

private Set<Integer> selectChangedLights(int lightCount, Random random) {
	int changeCount = random.nextInt(Math.min(2, lightCount)) + 1;
	int first = random.nextInt(lightCount) + 1;
	Set<Integer> changedLights = new HashSet<Integer>();

	changedLights.add(first);
	if (changeCount == 2) {
		int second = (first + random.nextInt(lightCount - 1)) % lightCount + 1;
		changedLights.add(second);
	}

	return changedLights;
}

private Set<Term> createNextState(
		SetTerm state,
		int lightCount,
		Set<Integer> changedLights) {

	Set<Term> nextState = new LinkedHashSet<Term>();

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

private Term createAction(int lightCount, Random random) {
	return Term.tuple(
			Term.sym("push"),
			Term.integer(random.nextInt(lightCount) + 1));
}

private Term createLightVariable(int index) {
	return Term.tuple(Term.sym("light"), Term.integer(index));
}

private void log(String message) {
	if (verbose) {
		Logger.msg(name, message);
	}
}

private Term createResult(List<Term> transitions, Set<Term> actions) {
	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(transitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}