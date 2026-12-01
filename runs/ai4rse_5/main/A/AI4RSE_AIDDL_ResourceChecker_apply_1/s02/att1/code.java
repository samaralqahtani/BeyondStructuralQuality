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
		consistent &= applyAction(action, operators, resources, step);
	}

	logResult(initialResources, constraints, resources, consistent);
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
		Term bounds = constraints.get(resource);

		resources.put(
				resource,
				new ResourceState(
						initialValue,
						bounds.get(Term.sym("min")).asNum(),
						bounds.get(Term.sym("max")).asNum()));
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

		Term instantiatedOperator = operator.substitute(substitution);
		boolean consistent = applyResourceChanges(instantiatedOperator, resources);
		advanceUnusedResources(resources, step);
		return consistent;
	}

	return true;
}

private boolean applyResourceChanges(
		Term operator,
		Map<Term, ResourceState> resources) {

	boolean consistent = true;
	Term resourceUsages = operator.getOrDefault(Term.sym("resource"), Term.set());

	for (Term usage : resourceUsages.asCollection()) {
		Term resource = usage.getKey();
		ResourceState state = resources.get(resource);

		if (state == null) {
			throw new IllegalArgumentException(
					"Resource " + resource + " used in action:\n" + operator
							+ "\nnot part of initial resource setting.");
		}

		NumericalTerm newValue = applyChange(state.currentValue(), usage.getValue());
		state.addValue(newValue);

		if (!state.isWithinBounds(newValue)) {
			consistent = false;
		}
	}

	return consistent;
}

private NumericalTerm applyChange(NumericalTerm currentValue, Term change) {
	Term operation = change.get(0);
	NumericalTerm operand = change.get(1).asNum();

	if (operation.equals(Term.sym("+"))) {
		return currentValue.add(operand);
	}
	if (operation.equals(Term.sym("-"))) {
		return currentValue.sub(operand);
	}
	if (operation.equals(Term.sym("="))) {
		return operand;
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
			state.addValue(state.currentValue());
		}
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
							+ resources.get(resource).profile());
		}
	} finally {
		Logger.decDepth();
	}
}

private static final class ResourceState {
	private final LinkedList<NumericalTerm> profile = new LinkedList<>();
	private final NumericalTerm minValue;
	private final NumericalTerm maxValue;

	private ResourceState(
			NumericalTerm initialValue,
			NumericalTerm minValue,
			NumericalTerm maxValue) {

		this.minValue = minValue;
		this.maxValue = maxValue;
		profile.add(initialValue);
	}

	private NumericalTerm currentValue() {
		return profile.getLast();
	}

	private void addValue(NumericalTerm value) {
		profile.addLast(value);
	}

	private boolean isWithinBounds(NumericalTerm value) {
		return !value.lessThan(minValue) && !value.greaterThan(maxValue);
	}

	private int profileSize() {
		return profile.size();
	}

	private LinkedList<NumericalTerm> profile() {
		return profile;
	}
}