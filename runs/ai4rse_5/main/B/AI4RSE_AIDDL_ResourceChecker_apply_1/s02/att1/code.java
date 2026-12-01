public Term apply(Term args) {
	CollectionTerm initialResources = args.get(0).asCollection();
	ListTerm plan = args.get(1).asList();
	Term constraints = args.get(2);
	SetTerm operators = args.get(3).asSet();

	ResourceState state = initializeResources(initialResources, constraints);

	int step = 0;
	for (Term action : plan) {
		step++;
		Term operator = findMatchingOperator(action, operators);
		if (operator != null) {
			applyResourceChanges(operator, state);
			advanceUnusedResources(state, step);
		}
	}

	logResult(initialResources, constraints, state);
	return Term.bool(state.consistent);
}

private ResourceState initializeResources(CollectionTerm initialResources, Term constraints) {
	ResourceState state = new ResourceState();

	for (Term entry : initialResources) {
		if (verbose) {
			Logger.msg(name, "Setting initial resource state: " + entry);
		}

		Term resource = entry.getKey();
		LinkedList<NumericalTerm> profile = new LinkedList<NumericalTerm>();
		profile.add(entry.getValue().asNum());

		state.profiles.put(resource, profile);
		state.minimumValues.put(
				resource,
				constraints.get(resource).get(Term.sym("min")).asNum());
		state.maximumValues.put(
				resource,
				constraints.get(resource).get(Term.sym("max")).asNum());
	}

	return state;
}

private Term findMatchingOperator(Term action, SetTerm operators) {
	for (Term operator : operators) {
		Substitution substitution = operator.get(PlanningTerm.Name).match(action);
		if (substitution != null) {
			return operator.substitute(substitution);
		}
	}
	return null;
}

private void applyResourceChanges(Term operator, ResourceState state) {
	CollectionTerm resourceChanges = operator
			.getOrDefault(Term.sym("resource"), Term.set())
			.asCollection();

	for (Term resourceUsage : resourceChanges) {
		Term resource = resourceUsage.getKey();
		Term change = resourceUsage.getValue();

		LinkedList<NumericalTerm> profile = state.profiles.get(resource);
		if (profile == null) {
			throw new IllegalArgumentException(
					"Resource " + resource + " used in action:\n" + operator
							+ "\nnot part of initial resource setting.");
		}

		NumericalTerm current = applyChange(profile.getLast(), change);
		profile.addLast(current);

		if (isOutsideBounds(resource, current, state)) {
			state.consistent = false;
		}
	}
}

private NumericalTerm applyChange(NumericalTerm current, Term change) {
	Term operation = change.get(0);
	NumericalTerm value = change.get(1).asNum();

	if (operation.equals(Term.sym("+"))) {
		return current.add(value);
	}
	if (operation.equals(Term.sym("-"))) {
		return current.sub(value);
	}
	if (operation.equals(Term.sym("="))) {
		return value;
	}

	throw new IllegalArgumentException(
			"Unsupported resource change " + change + ".\n"
					+ "\tUse (= n), (+ n), or (- n) to set, increase, "
					+ "or decrease current value to/by numerical n.");
}

private boolean isOutsideBounds(
		Term resource,
		NumericalTerm value,
		ResourceState state) {
	return value.greaterThan(state.maximumValues.get(resource))
			|| value.lessThan(state.minimumValues.get(resource));
}

private void advanceUnusedResources(ResourceState state, int step) {
	int expectedProfileSize = step + 1;

	for (LinkedList<NumericalTerm> profile : state.profiles.values()) {
		if (profile.size() < expectedProfileSize) {
			profile.addLast(profile.getLast());
		}
	}
}

private void logResult(
		CollectionTerm initialResources,
		Term constraints,
		ResourceState state) {
	if (!verbose) {
		return;
	}

	Logger.msg(name, "Profile consistent? " + state.consistent);
	Logger.incDepth();
	try {
		for (Term entry : initialResources) {
			Term resource = entry.getKey();
			Logger.msg(
					name,
					resource + " " + constraints.get(resource)
							+ state.profiles.get(resource));
		}
	} finally {
		Logger.decDepth();
	}
}

private static final class ResourceState {
	private final Map<Term, LinkedList<NumericalTerm>> profiles =
			new HashMap<Term, LinkedList<NumericalTerm>>();
	private final Map<Term, NumericalTerm> minimumValues =
			new HashMap<Term, NumericalTerm>();
	private final Map<Term, NumericalTerm> maximumValues =
			new HashMap<Term, NumericalTerm>();
	private boolean consistent = true;
}