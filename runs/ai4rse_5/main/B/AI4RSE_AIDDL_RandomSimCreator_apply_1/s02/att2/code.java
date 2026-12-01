public Term apply(Term args) {
	int lightCount = args.getIntValue();
	Random random = new Random();
	Set<Term> actions = new LinkedHashSet<Term>();
	List<Term> transitions = new ArrayList<Term>();

	ComboIterator<Term> combinations =
			new ComboIterator<Term>(createStateChoices(lightCount));

	for (List<Term> combination : combinations) {
		SetTerm state = createState(combination);
		createTransitionsWithLogging(
				state, lightCount, random, actions, transitions);
	}

	log("Transitions: " + transitions.size());
	log("Actions: " + actions.size());

	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(transitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}

private List<List<Term>> createStateChoices(int lightCount) {
	return java.util.stream.IntStream.range(0, lightCount)
			.mapToObj(index -> java.util.Arrays.asList(
					Term.sym("true"),
					Term.sym("false")))
			.collect(java.util.stream.Collectors.toList());
}

private SetTerm createState(List<Term> combination) {
	final Term trueValue = Term.sym("true");

	Set<Term> values = java.util.stream.IntStream
			.range(0, combination.size())
			.mapToObj(index -> Term.keyVal(
					createLightVariable(index + 1),
					Term.bool(combination.get(index).equals(trueValue))))
			.collect(java.util.stream.Collectors.toCollection(
					LinkedHashSet<Term>::new));

	return Term.set(values);
}

private void createTransitionsWithLogging(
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

	int transitionCount = Math.min(
			random.nextInt(3) + 1,
			changeOptions.size());

	changeOptions.subList(0, transitionCount).forEach(changedLights ->
			addTransition(
					state,
					lightCount,
					changedLights,
					random,
					actions,
					transitions));
}

private List<Set<Integer>> createChangeOptions(int lightCount) {
	return java.util.stream.IntStream.rangeClosed(1, lightCount)
			.boxed()
			.flatMap(first -> java.util.stream.IntStream
					.rangeClosed(first, lightCount)
					.mapToObj(second -> createChangeOption(first, second)))
			.collect(java.util.stream.Collectors.toList());
}

private Set<Integer> createChangeOption(int first, int second) {
	Set<Integer> changedLights = new LinkedHashSet<Integer>();
	changedLights.add(first);
	changedLights.add(second);
	return changedLights;
}

private void addTransition(
		SetTerm state,
		int lightCount,
		Set<Integer> changedLights,
		Random random,
		Set<Term> actions,
		List<Term> transitions) {

	Set<Term> nextState = java.util.stream.IntStream
			.rangeClosed(1, lightCount)
			.mapToObj(index -> createNextValue(state, index, changedLights))
			.collect(java.util.stream.Collectors.toCollection(
					LinkedHashSet<Term>::new));

	Term action = Term.tuple(
			Term.sym("push"),
			Term.integer(random.nextInt(lightCount) + 1));

	actions.add(action);
	transitions.add(Term.keyVal(
			Term.tuple(action, state),
			Term.set(nextState)));

	log("Action: " + action);
	log("Next state: " + nextState);
}

private Term createNextValue(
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

private Term createLightVariable(int index) {
	return Term.tuple(Term.sym("light"), Term.integer(index));
}

private void log(String message) {
	if (verbose) {
		Logger.msg(name, message);
	}
}