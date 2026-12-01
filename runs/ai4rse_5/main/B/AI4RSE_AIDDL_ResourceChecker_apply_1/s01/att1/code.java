private static final Term RESOURCE = Term.sym("resource");
private static final Term MIN = Term.sym("min");
private static final Term MAX = Term.sym("max");
private static final Term ADD = Term.sym("+");
private static final Term SUBTRACT = Term.sym("-");
private static final Term SET = Term.sym("=");

private static final class ResourceState {
	private final NumericalTerm min;
	private final NumericalTerm max;
	private final LinkedList<NumericalTerm> profile = new LinkedList<>();

	private ResourceState(NumericalTerm initial, NumericalTerm min, NumericalTerm max) {
		this.min = min;
		this.max = max;
		this.profile.add(initial);
	}

	private NumericalTerm current() {
		return profile.getLast();
	}

	private void add(NumericalTerm value) {
		profile.addLast(value);
	}

	private void carryForward(int step) {
		if (profile.size() < step + 1) {
			profile.addLast(current());
		}
	}

	private boolean isWithinBounds(NumericalTerm value) {
		return !value.greaterThan(max) && !value.lessThan(min);
	}
}

public Term apply(Term args) {
	CollectionTerm initialResources = args.get(0).asCollection();
	ListTerm plan = args.get(1).asList();
	Term constraints = args.get(2);
	SetTerm operators = args.get(3).asSet();

	Map<Term, ResourceState> resources =
			initializeResources(initialResources, constraints);

	boolean consistent = true;
	int step = 0;

	for (Term action : plan) {
		step++;
		Term operator = findMatchingOperator(action, operators);
		if (operator == null) {
			continue;
		}

		if (!applyResourceChanges(operator, resources)) {
			consistent = false;
		}
		advanceUnusedResources(resources, step);
	}

	logResult(initialResources, constraints, resources, consistent);
	return Term.bool(consistent);
}

private Map<Term, ResourceState> initializeResources(
		CollectionTerm initialResources, Term constraints) {
	Map<Term, ResourceState> resources = new HashMap<>();

	for (Term entry : initialResources) {
		if (verbose) {
			Logger.msg(name, "Setting initial resource state: " + entry);
		}

		Term resource = entry.getKey();
		NumericalTerm initial = (NumericalTerm) entry.getValue();
		Term bounds = constraints.get(resource);

		resources.put(resource, new ResourceState(
				initial,
				bounds.get(MIN).asNum(),
				bounds.get(MAX).asNum()));
	}

	return resources;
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

private boolean applyResourceChanges(
		Term operator, Map<Term, ResourceState> resources) {
	boolean consistent = true;
	CollectionTerm usages =
			operator.getOrDefault(RESOURCE, Term.set()).asCollection();

	for (Term usage : usages) {
		Term resource = usage.getKey();
		ResourceState state = resources.get(resource);

		if (state == null) {
			throw new IllegalArgumentException(
					"Resource " + resource + " used in action:\n"
					+ operator
					+ "\nnot part of initial resource setting.");
		}

		NumericalTerm value = calculateNewValue(state.current(), usage.getValue());
		state.add(value);

		if (!state.isWithinBounds(value)) {
			consistent = false;
		}
	}

	return consistent;
}

private NumericalTerm calculateNewValue(
		NumericalTerm current, Term change) {
	Term operation = change.get(0);
	NumericalTerm value = (NumericalTerm) change.get(1);

	if (ADD.equals(operation)) {
		return current.add(value);
	}
	if (SUBTRACT.equals(operation)) {
		return current.sub(value);
	}
	if (SET.equals(operation)) {
		return value;
	}

	throw new IllegalArgumentException(
			"Unsupported resource change " + change + ".\n"
			+ "\tUse (= n), (+ n), or (- n) to set, increase, "
			+ "or decrease current value to/by numerical n.");
}

private void advanceUnusedResources(
		Map<Term, ResourceState> resources, int step) {
	for (ResourceState state : resources.values()) {
		state.carryForward(step);
	}
}

private void logResult(
		CollectionTerm initialResources,
		Term constraints,
		Map<Term, ResourceState> resources,
		boolean consistent) {
	if (!verbose) {
		return;
	}

	Logger.msg(name, "Profile consistent? " + consistent);
	Logger.incDepth();
	try {
		for (Term entry : initialResources) {
			Term resource = entry.getKey();
			Logger.msg(
					name,
					resource + " " + constraints.get(resource)
					+ resources.get(resource).profile);
		}
	} finally {
		Logger.decDepth();
	}
}