public Term apply(Term args) {
	int lightCount = args.getIntValue();
	Random random = new Random();
	Set<Term> actions = new LinkedHashSet<Term>();
	List<Term> transitions = new ArrayList<Term>();

	ComboIterator<Term> states =
			new ComboIterator<Term>(createStateChoices(lightCount));

	for (List<Term> values : states) {
		processState(
				createState(values),
				lightCount,
				random,
				actions,
				transitions);
	}

	log("Transitions: " + transitions.size());
	log("Actions: " + actions.size());
	return createResult(transitions, actions);
}

private List<List<Term>> createStateChoices(int lightCount) {
	return java.util.stream.IntStream.range(0, lightCount)
			.<List<Term>>mapToObj(index -> java.util.Arrays.asList(
					Term.sym("true"),
					Term.sym("false")))
			.collect(java.util.stream.Collectors.toList());
}

private SetTerm createState(final List<Term> values) {
	final Term trueValue = Term.sym("true");

	Set<Term> assignments = java.util.stream.IntStream
			.range(0, values.size())
			.mapToObj(index -> Term.keyVal(
					createLightVariable(index + 1),
					Term.bool(trueValue.equals(values.get(index)))))
			.collect(java.util.stream.Collectors.toCollection(
					HashSet<Term>::new));

	return Term.set(assignments);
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

	for (int index = 0; index < transitionCount; index++) {
		Set<Integer> changedLights =
				selectChangedLights(lightCount, random);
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

private Set<Integer> selectChangedLights(
		int lightCount,
		Random random) {

	List<Integer> lightIndexes = java.util.stream.IntStream
			.rangeClosed(1, lightCount)
			.boxed()
			.collect(java.util.stream.Collectors.toList());

	java.util.Collections.shuffle(lightIndexes, random);

	int changeCount = Math.min(random.nextInt(2) + 1, lightCount);
	return new HashSet<Integer>(
			lightIndexes.subList(0, changeCount));
}

private Set<Term> createNextState(
		final SetTerm state,
		int lightCount,
		final Set<Integer> changedLights) {

	return java.util.stream.IntStream.rangeClosed(1, lightCount)
			.mapToObj(index -> createNextAssignment(
					state,
					index,
					changedLights))
			.collect(java.util.stream.Collectors.toCollection(
					LinkedHashSet<Term>::new));
}

private Term createNextAssignment(
		SetTerm state,
		int index,
		Set<Integer> changedLights) {

	Term variable = createLightVariable(index);
	boolean currentValue = state.get(variable).getBooleanValue();
	boolean nextValue = currentValue != changedLights.contains(index);
	return Term.keyVal(variable, Term.bool(nextValue));
}

private Term createAction(int lightCount, Random random) {
	return Term.tuple(
			Term.sym("push"),
			Term.integer(random.nextInt(lightCount) + 1));
}

private Term createLightVariable(int index) {
	return Term.tuple(
			Term.sym("light"),
			Term.integer(index));
}

private void log(String message) {
	if (verbose) {
		Logger.msg(name, message);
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