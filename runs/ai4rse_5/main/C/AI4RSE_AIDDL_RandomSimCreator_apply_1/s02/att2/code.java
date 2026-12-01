public Term apply(Term args) {
	Random random = new Random();
	int lightCount = args.getIntValue();
	Term trueValue = Term.sym("true");

	Set<Term> actions = new LinkedHashSet<>();
	List<Term> stateTransitions = new ArrayList<>();
	List<List<Term>> choices = new ArrayList<>();

	for (int i = 0; i < lightCount; i++) {
		List<Term> values = new ArrayList<>();
		values.add(trueValue);
		values.add(Term.sym("false"));
		choices.add(values);
	}

	for (List<Term> combination : new ComboIterator<Term>(choices)) {
		Set<Term> stateValues = new LinkedHashSet<>();

		for (int i = 0; i < combination.size(); i++) {
			Term variable = Term.tuple(Term.sym("light"), Term.integer(i + 1));
			stateValues.add(Term.keyVal(
					variable,
					Term.bool(combination.get(i).equals(trueValue))));
		}

		SetTerm state = Term.set(stateValues);

		if (verbose) {
			Logger.msg(name, "State: " + state);
			Logger.incDepth();
		}

		int transitionCount = random.nextInt(3) + 1;
		for (int j = 0; j < transitionCount; j++) {
			List<Integer> lightIndexes = new ArrayList<>();

			for (int i = 1; i <= lightCount; i++) {
				lightIndexes.add(i);
			}

			java.util.Collections.shuffle(lightIndexes, random);
			int changeCount = Math.min(lightCount, random.nextInt(2) + 1);
			Set<Integer> changedLights =
					new HashSet<>(lightIndexes.subList(0, changeCount));
			Set<Term> nextState = new LinkedHashSet<>();

			for (int i = 1; i <= lightCount; i++) {
				Term variable = Term.tuple(Term.sym("light"), Term.integer(i));
				Term currentValue = state.get(variable);
				Term nextValue = changedLights.contains(i)
						? Term.bool(!currentValue.getBooleanValue())
						: currentValue;

				nextState.add(Term.keyVal(variable, nextValue));
			}

			Term action = Term.tuple(
					Term.sym("push"),
					Term.integer(random.nextInt(lightCount) + 1));

			actions.add(action);
			stateTransitions.add(Term.keyVal(
					Term.tuple(action, state),
					Term.set(nextState)));

			log("Action: " + action);
			log("Next state: " + nextState);
		}

		if (verbose) {
			Logger.decDepth();
		}
	}

	log("Transitions: " + stateTransitions.size());
	log("Actions:" + actions.size());

	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}

private void log(String message) {
	if (verbose) {
		Logger.msg(name, message);
	}
}