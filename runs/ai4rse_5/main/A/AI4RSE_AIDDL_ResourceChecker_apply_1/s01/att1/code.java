private static final Term RESOURCE = Term.sym("resource");
private static final Term MIN = Term.sym("min");
private static final Term MAX = Term.sym("max");
private static final Term ADD = Term.sym("+");
private static final Term SUBTRACT = Term.sym("-");
private static final Term ASSIGN = Term.sym("=");

public Term apply(Term args) {
	CollectionTerm initialResources = args.get(0).asCollection();
	ListTerm plan = args.get(1).asList();
	Term constraints = args.get(2);
	SetTerm operators = args.get(3).asSet();

	Map<Term, ResourceState> resources = initializeResources(initialResources, constraints);

	boolean consistent = true;
	int step = 0;

	for (Term action : plan) {
		step++;
		if (!applyAction(action, operators, resources, step)) {
			consistent = false;
		}
	}

	logResult(consistent, initialResources, constraints, resources);
	return Term.bool(consistent);
}

private Map<Term, ResourceState> initializeResources(
		CollectionTerm initialResources,
		Term constraints) {

	Map<Term, ResourceState> resources = new HashMap<>();

	for (Term entry : initialResources) {
		if (verbose) {
			Logger.msg(name, "Setting initial resource state: " + entry);
		}

		Term resource = entry.getKey();
		NumericalTerm initialValue = entry.getValue().asNum();
		Term resourceConstraints = constraints.get(resource);

		resources.put(
				resource,
				new ResourceState(
						initialValue,
						resourceConstraints.get(MIN).asNum(),
						resourceConstraints.get(MAX).asNum()));
	}

	return resources;
}

private boolean applyAction(
		Term action,
		SetTerm operators,
		Map<Term, ResourceState> resources,
		int step) {

	for (Term operator : operators) {
		Substitution substitution = operator.get(PlanningTerm.Name).match(action);
		if (substitution == null) {
			continue;
		}

		Term substitutedOperator = operator.substitute(substitution);
		boolean consistent = applyResourceChanges(substitutedOperator, resources);
		advanceUnusedResources(resources, step);
		return consistent;
	}

	return true;
}

private boolean applyResourceChanges(
		Term operator,
		Map<Term, ResourceState> resources) {

	boolean consistent = true;
	CollectionTerm resourceChanges =
			operator.getOrDefault(RESOURCE, Term.set()).asCollection();

	for (Term resourceUsage : resourceChanges) {
		Term resource = resourceUsage.getKey();
		ResourceState state = requireResource(resource, operator, resources);
		NumericalTerm newValue = calculateNewValue(
				state.currentValue(),
				resourceUsage.getValue());

		state.add(newValue);

		if (!state.isWithinBounds(newValue)) {
			consistent = false;
		}
	}

	return consistent;
}

private ResourceState requireResource(
		Term resource,
		Term operator,
		Map<Term, ResourceState> resources) {

	ResourceState state = resources.get(resource);
	if (state == null) {
		throw new IllegalArgumentException(
				"Resource " + resource + " used in action:\n"
						+ operator
						+ "\nnot part of initial resource setting.");
	}
	return state;
}

private NumericalTerm calculateNewValue(NumericalTerm current, Term change) {
	Term operation = change.get(0);
	NumericalTerm value = change.get(1).asNum();

	if (ADD.equals(operation)) {
		return current.add(value);
	}
	if (SUBTRACT.equals(operation)) {
		return current.sub(value);
	}
	if (ASSIGN.equals(operation)) {
		return value;
	}

	throw new IllegalArgumentException(
			"Unsupported resource change " + change + ".\n"
					+ "\tUse (= n), (+ n), or (- n) to set, increase, or decrease "
					+ "the current value to/by numerical n.");
}

private void advanceUnusedResources(
		Map<Term, ResourceState> resources,
		int step) {

	int expectedProfileSize = step + 1;
	for (ResourceState state : resources.values()) {
		if (state.profileSize() < expectedProfileSize) {
			state.repeatCurrentValue();
		}
	}
}

private void logResult(
		boolean consistent,
		CollectionTerm initialResources,
		Term constraints,
		Map<Term, ResourceState> resources) {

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
							+ resources.get(resource).profile());
		}
	} finally {
		Logger.decDepth();
	}
}

private static final class ResourceState {
	private final LinkedList<NumericalTerm> profile = new LinkedList<>();
	private final NumericalTerm minimum;
	private final NumericalTerm maximum;

	private ResourceState(
			NumericalTerm initialValue,
			NumericalTerm minimum,
			NumericalTerm maximum) {
		this.minimum = minimum;
		this.maximum = maximum;
		profile.add(initialValue);
	}

	private NumericalTerm currentValue() {
		return profile.getLast();
	}

	private void add(NumericalTerm value) {
		profile.addLast(value);
	}

	private void repeatCurrentValue() {
		profile.addLast(currentValue());
	}

	private boolean isWithinBounds(NumericalTerm value) {
		return !value.greaterThan(maximum) && !value.lessThan(minimum);
	}

	private int profileSize() {
		return profile.size();
	}

	private LinkedList<NumericalTerm> profile() {
		return profile;
	}
}