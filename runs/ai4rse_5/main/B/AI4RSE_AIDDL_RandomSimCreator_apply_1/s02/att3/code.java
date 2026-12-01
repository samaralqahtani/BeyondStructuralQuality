public Term apply(Term args) {
	int lightCount = args.getIntValue();
	Random random = new Random();
	Set<Term> actions = new LinkedHashSet<Term>();
	List<Term> transitions = new ArrayList<Term>();

	ComboIterator<Term> combinations =
			new ComboIterator<Term>(createStateChoices(lightCount));

	for (List<Term> combination : combinations) {
		processState(
				createState(combination),
				lightCount,
				random,
				actions,
				transitions);
	}

	logSummary(transitions.size(), actions.size());
	return createResult(transitions, actions);
}

private List<List<Term>> createStateChoices(int lightCount) {
	List<List<Term>> choices = new ArrayList<List<Term>>();
	List<Term> booleanValues = createBooleanValues();

	for (int i = 0; i < lightCount; i++) {
		choices.add(booleanValues);
	}
	return choices;
}

private List<Term> createBooleanValues() {
	List<Term> values = new ArrayList<Term>();
	values.add(Term.sym("true"));
	values.add(Term.sym("false"));
	return values;
}

private SetTerm createState(List<Term> combination) {
	Set<Term> state = new LinkedHashSet<Term>();

	for (int i = 0; i < combination.size(); i++) {
		state.add(createAssignment(
				i + 1,
				combination.get(i).equals(Term.sym("true"))));
	}
	return Term.set(state);
}

private void processState(
		SetTerm state,
		int lightCount,
		Random random,
		Set<Term> actions,
		List<Term> transitions) {

	if (!verbose) {
		createTransitions(state, lightCount, random, actions, transitions);
		return;
	}

	Logger.msg(name, "State: " + state);
	Logger.incDepth();
	try {
		createTransitions(state, lightCount, random, actions, transitions);
	} finally {
		Logger.decDepth();
	}
}

private void createTransitions(
		SetTerm state,
		int lightCount,
		Random random,
		Set<Term> actions,
		List<Term> transitions) {

	List<Set<Integer>> changeOptions = createChangeOptions(lightCount);
	java.util.Collections.shuffle(changeOptions, random);

	int transitionCount = random.nextInt(
			Math.min(3, changeOptions.size())) + 1;

	for (int i = 0; i < transitionCount; i++) {
		addTransition(
				state,
				lightCount,
				changeOptions.get(i),
				random,
				actions,
				transitions);
	}
}

private List<Set<Integer>> createChangeOptions(int lightCount) {
	List<Set<Integer>> options = new ArrayList<Set<Integer>>();

	for (int first = 1; first <= lightCount; first++) {
		options.add(createChangeOption(first));

		for (int second = first + 1; second <= lightCount; second++) {
			options.add(createChangeOption(first, second));
		}
	}
	return options;
}

private Set<Integer> createChangeOption(int... indices) {
	Set<Integer> option = new LinkedHashSet<Integer>();

	for (int index : indices) {
		option.add(index);
	}
	return option;
}

private void addTransition(
		SetTerm state,
		int lightCount,
		Set<Integer> changedLights,
		Random random,
		Set<Term> actions,
		List<Term> transitions) {

	Set<Term> nextState = createNextState(
			state,
			lightCount,
			changedLights);
	Term action = createAction(lightCount, random);

	actions.add(action);
	transitions.add(Term.keyVal(
			Term.tuple(action, state),
			Term.set(nextState)));

	logTransition(action, nextState);
}

private Set<Term> createNextState(
		SetTerm state,
		int lightCount,
		Set<Integer> changedLights) {

	Set<Term> nextState = new LinkedHashSet<Term>();

	for (int index = 1; index <= lightCount; index++) {
		nextState.add(createNextAssignment(state, index, changedLights));
	}
	return nextState;
}

private Term createNextAssignment(
		SetTerm state,
		int index,
		Set<Integer> changedLights) {

	Term variable = createLightVariable(index);
	boolean currentValue = state.get(variable).getBooleanValue();
	boolean nextValue = changedLights.contains(index)
			? !currentValue
			: currentValue;

	return Term.keyVal(variable, Term.bool(nextValue));
}

private Term createAssignment(int index, boolean value) {
	return Term.keyVal(createLightVariable(index), Term.bool(value));
}

private Term createLightVariable(int index) {
	return Term.tuple(Term.sym("light"), Term.integer(index));
}

private Term createAction(int lightCount, Random random) {
	return Term.tuple(
			Term.sym("push"),
			Term.integer(random.nextInt(lightCount) + 1));
}

private void logTransition(Term action, Set<Term> nextState) {
	if (verbose) {
		Logger.msg(name, "Action: " + action);
		Logger.msg(name, "Next state: " + nextState);
	}
}

private void logSummary(int transitionCount, int actionCount) {
	if (verbose) {
		Logger.msg(name, "Transitions: " + transitionCount);
		Logger.msg(name, "Actions: " + actionCount);
	}
}

private Term createResult(
		List<Term> transitions,
		Set<Term> actions) {

	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(transitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}