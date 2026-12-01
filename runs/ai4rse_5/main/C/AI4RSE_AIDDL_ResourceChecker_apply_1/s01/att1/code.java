private static final Term MIN = Term.sym("min");
private static final Term MAX = Term.sym("max");
private static final Term RESOURCE = Term.sym("resource");
private static final Term INCREASE = Term.sym("+");
private static final Term DECREASE = Term.sym("-");
private static final Term ASSIGN = Term.sym("=");

public Term apply(Term args) {
	CollectionTerm initialResources = args.get(0).asCollection();
	ListTerm plan = args.get(1).asList();
	Term constraints = args.get(2);
	SetTerm operators = args.get(3).asSet();

	ResourceState state = initializeState(initialResources, constraints);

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

private ResourceState initializeState(CollectionTerm initialResources, Term constraints) {
	ResourceState state = new ResourceState();

	for (Term entry : initialResources) {
		if (verbose) {
			Logger.msg(name, "Setting initial resource state: " + entry);
		}

		Term resource = entry.getKey();
		LinkedList<NumericalTerm> profile = new LinkedList<>();
		profile.add(entry.getValue().asNum());

		state.profiles.put(resource, profile);
		state.minimumValues.put(resource, constraints.get(resource).get(MIN).asNum());
		state.maximumValues.put(resource, constraints.get(resource).get(MAX).asNum());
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
	CollectionTerm resourceUsages =
			operator.getOrDefault(RESOURCE, Term.set()).asCollection();

	for (Term usage : resourceUsages) {
		Term resource = usage.getKey();
		Term change = usage.getValue();

		LinkedList<NumericalTerm> profile = state.profiles.get(resource);
		if (profile == null) {
			throw new IllegalArgumentException(
					"Resource " + resource + " used in action:\n"
							+ operator
							+ "\nnot part of initial resource setting.");
		}

		NumericalTerm updatedValue = applyChange(profile.getLast(), change);
		profile.addLast(updatedValue);

		if (isOutsideBounds(resource, updatedValue, state)) {
			state.consistent = false;
		}
	}
}

private NumericalTerm applyChange(NumericalTerm currentValue, Term change) {
	Term operation = change.get(0);
	NumericalTerm operand = change.get(1).asNum();

	if (INCREASE.equals(operation)) {
		return currentValue.add(operand);
	}
	if (DECREASE.equals(operation)) {
		return currentValue.sub(operand);
	}
	if (ASSIGN.equals(operation)) {
		return operand;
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
	for (LinkedList<NumericalTerm> profile : state.profiles.values()) {
		if (profile.size() < step + 1) {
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
			new HashMap<>();
	private final Map<Term, NumericalTerm> minimumValues = new HashMap<>();
	private final Map<Term, NumericalTerm> maximumValues = new HashMap<>();
	private boolean consistent = true;
}