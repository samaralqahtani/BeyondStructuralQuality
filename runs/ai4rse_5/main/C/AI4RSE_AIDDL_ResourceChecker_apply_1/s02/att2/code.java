public Term apply(Term args) {
	CollectionTerm initialResources = args.get(0).asCollection();
	ListTerm plan = args.get(1).asList();
	Term constraints = args.get(2);
	SetTerm operators = args.get(3).asSet();

	final Term minimumKey = Term.sym("min");
	final Term maximumKey = Term.sym("max");
	final Term resourceKey = Term.sym("resource");
	final Term addition = Term.sym("+");
	final Term subtraction = Term.sym("-");
	final Term assignment = Term.sym("=");

	final Map<Term, LinkedList<NumericalTerm>> profiles = new HashMap<>();
	final Map<Term, NumericalTerm> minimumValues = new HashMap<>();
	final Map<Term, NumericalTerm> maximumValues = new HashMap<>();

	initialResources.forEach(entry -> {
		if (verbose) {
			Logger.msg(name, "Setting initial resource state: " + entry);
		}

		Term resource = entry.getKey();
		NumericalTerm initialValue = entry.getValue().asNum();
		LinkedList<NumericalTerm> profile = new LinkedList<>();
		profile.add(initialValue);
		profiles.put(resource, profile);

		Term bounds = constraints.get(resource);
		minimumValues.put(resource, bounds.get(minimumKey).asNum());
		maximumValues.put(resource, bounds.get(maximumKey).asNum());
	});

	final Map<Term, java.util.function.BinaryOperator<NumericalTerm>> changeOperations =
			new HashMap<>();
	changeOperations.put(addition, (current, value) -> current.add(value));
	changeOperations.put(subtraction, (current, value) -> current.sub(value));
	changeOperations.put(assignment, (current, value) -> value);

	final boolean[] consistent = { true };

	plan.forEach(action ->
		java.util.stream.StreamSupport.stream(operators.spliterator(), false)
			.filter(operator ->
					operator.get(PlanningTerm.Name).match(action) != null)
			.map(operator ->
					operator.substitute(
							operator.get(PlanningTerm.Name).match(action)))
			.findFirst()
			.ifPresent(operator -> {
				profiles.values().forEach(profile ->
						profile.addLast(profile.getLast()));

				operator.getOrDefault(resourceKey, Term.set())
						.asCollection()
						.forEach(usage -> {
							Term resource = usage.getKey();
							LinkedList<NumericalTerm> profile = profiles.get(resource);

							if (profile == null) {
								throw new IllegalArgumentException(
										"Resource " + resource + " used in action:\n"
												+ operator
												+ "\nnot part of initial resource setting.");
							}

							Term change = usage.getValue();
							java.util.function.BinaryOperator<NumericalTerm> operation =
									changeOperations.get(change.get(0));

							if (operation == null) {
								throw new IllegalArgumentException(
										"Unsupported resource change " + change + ".\n"
												+ "\tUse (= n), (+ n), or (- n) to set, "
												+ "increase, or decrease current value "
												+ "to/by numerical n.");
							}

							NumericalTerm current = operation.apply(
									profile.getLast(),
									change.get(1).asNum());

							profile.removeLast();
							profile.addLast(current);

							consistent[0] &=
									!current.greaterThan(maximumValues.get(resource))
									& !current.lessThan(minimumValues.get(resource));
						});
			})
	);

	if (verbose) {
		Logger.msg(name, "Profile consistent? " + consistent[0]);
		Logger.incDepth();
		try {
			initialResources.forEach(entry -> {
				Term resource = entry.getKey();
				Logger.msg(
						name,
						resource + " " + constraints.get(resource)
								+ profiles.get(resource));
			});
		} finally {
			Logger.decDepth();
		}
	}

	return Term.bool(consistent[0]);
}