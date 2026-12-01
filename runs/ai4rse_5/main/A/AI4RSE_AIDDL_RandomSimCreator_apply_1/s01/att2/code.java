public Term apply(Term args) {
	int lightCount = args.getIntValue();
	Random random = new Random();

	Term trueValue = Term.sym("true");
	Term falseValue = Term.sym("false");
	Term lightSymbol = Term.sym("light");
	Term pushSymbol = Term.sym("push");

	List<Term> booleanChoices = Arrays.asList(trueValue, falseValue);
	List<List<Term>> choices = new ArrayList<>(
			Collections.nCopies(lightCount, booleanChoices));

	Set<Term> actions = new LinkedHashSet<>();
	List<Term> stateTransitions = new ArrayList<>();

	for (List<Term> combination : new ComboIterator<Term>(choices)) {
		Set<Term> stateValues = IntStream.range(0, combination.size())
				.mapToObj(index -> Term.keyVal(
						Term.tuple(lightSymbol, Term.integer(index + 1)),
						Term.bool(trueValue.equals(combination.get(index)))))
				.collect(Collectors.toSet());
		SetTerm state = Term.set(stateValues);

		if (verbose) {
			Logger.msg(name, "State: " + state);
			Logger.incDepth();
		}

		int transitionCount = random.nextInt(3) + 1;
		for (int transition = 0; transition < transitionCount; transition++) {
			int changeCount = random.nextInt(Math.min(2, lightCount)) + 1;
			Set<Integer> changedLights = random
					.ints(1, lightCount + 1)
					.distinct()
					.limit(changeCount)
					.boxed()
					.collect(Collectors.toSet());

			Set<Term> nextState = IntStream.rangeClosed(1, lightCount)
					.mapToObj(index -> {
						Term variable = Term.tuple(
								lightSymbol, Term.integer(index));
						boolean currentValue =
								state.get(variable).getBooleanValue();
						return Term.keyVal(
								variable,
								Term.bool(currentValue
										!= changedLights.contains(index)));
					})
					.collect(Collectors.toCollection(LinkedHashSet::new));

			Term action = Term.tuple(
					pushSymbol,
					Term.integer(random.nextInt(lightCount) + 1));

			actions.add(action);
			stateTransitions.add(Term.keyVal(
					Term.tuple(action, state),
					Term.set(nextState)));

			if (verbose) {
				Logger.msg(name, "Action: " + action);
				Logger.msg(name, "Next state: " + nextState);
			}
		}

		if (verbose) {
			Logger.decDepth();
		}
	}

	if (verbose) {
		Logger.msg(name, "Transitions: " + stateTransitions.size());
		Logger.msg(name, "Actions: " + actions.size());
	}

	LockableList result = new LockableList();
	result.add(Term.keyVal(TransKey, Term.list(stateTransitions)));
	result.add(Term.keyVal(ActionsKey, Term.set(actions)));
	return Term.list(result);
}