private static final Term MIN_KEY = Term.sym("min");
private static final Term MAX_KEY = Term.sym("max");
private static final Term RESOURCE_KEY = Term.sym("resource");
private static final Term ADD = Term.sym("+");
private static final Term SUBTRACT = Term.sym("-");
private static final Term ASSIGN = Term.sym("=");

public Term apply(Term args) {
	Term initialResources = args.get(0);
	Term plan = args.get(1);
	Term constraints = args.get(2);
	Term operators = args.get(3);

	Map<Term, LinkedList<NumericalTerm>> profiles =
			initializeProfiles(initialResources, constraints);

	boolean consistent = true;
	int step = 0;

	for (Term action : plan.asList()) {
		step++;
		consistent = applyAction(
				action, operators, constraints, profiles, step) && consistent;
	}

	logResult(initialResources, constraints, profiles, consistent);
	return Term.bool(consistent);
}

private Map<Term, LinkedList<NumericalTerm>> initializeProfiles(
		Term initialResources,
		Term constraints) {
	Map<Term, LinkedList<NumericalTerm>> profiles = new HashMap<>();

	for (Term entry : initialResources.asCollection()) {
		logInitialResource(entry);

		LinkedList<NumericalTerm> profile = new LinkedList<>();
		profile.add(entry.getValue().asNum());
		profiles.put(entry.getKey(), profile);

		validateConstraints(entry.getKey(), constraints);
	}

	return profiles;
}

private void logInitialResource(Term entry) {
	if (verbose) {
		Logger.msg(name, "Setting initial resource state: " + entry);
	}
}

private void validateConstraints(Term resource, Term constraints) {
	Term bounds = constraints.get(resource);
	bounds.get(MIN_KEY).asNum();
	bounds.get(MAX_KEY).asNum();
}

private boolean applyAction(
		Term action,
		Term operators,
		Term constraints,
		Map<Term, LinkedList<NumericalTerm>> profiles,
		int step) {
	for (Term operator : operators.asSet()) {
		Substitution substitution =
				operator.get(PlanningTerm.Name).match(action);

		if (substitution != null) {
			return applyOperator(
					operator.substitute(substitution),
					constraints,
					profiles,
					step);
		}
	}

	return true;
}

private boolean applyOperator(
		Term operator,
		Term constraints,
		Map<Term, LinkedList<NumericalTerm>> profiles,
		int step) {
	boolean consistent = true;
	Term usages = operator.getOrDefault(RESOURCE_KEY, Term.set());

	for (Term usage : usages.asCollection()) {
		NumericalTerm current = applyResourceUsage(usage, operator, profiles);
		consistent = isWithinBounds(
				usage.getKey(), current, constraints) && consistent;
	}

	advanceUnusedResources(profiles, step);
	return consistent;
}

private NumericalTerm applyResourceUsage(
		Term usage,
		Term operator,
		Map<Term, LinkedList<NumericalTerm>> profiles) {
	Term resource = usage.getKey();
	LinkedList<NumericalTerm> profile = profiles.get(resource);

	if (profile == null) {
		throw new IllegalArgumentException(
				"Resource " + resource + " used in action:\n"
						+ operator
						+ "\nnot part of initial resource setting.");
	}

	NumericalTerm updatedValue =
			applyChange(profile.getLast(), usage.getValue());
	profile.addLast(updatedValue);
	return updatedValue;
}

private NumericalTerm applyChange(
		NumericalTerm current,
		Term change) {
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
					+ "\tUse (= n), (+ n), or (- n) to set, increase, "
					+ "or decrease current value to/by numerical n.");
}

private boolean isWithinBounds(
		Term resource,
		NumericalTerm value,
		Term constraints) {
	Term bounds = constraints.get(resource);
	NumericalTerm minimum = bounds.get(MIN_KEY).asNum();
	NumericalTerm maximum = bounds.get(MAX_KEY).asNum();

	return !value.greaterThan(maximum) && !value.lessThan(minimum);
}

private void advanceUnusedResources(
		Map<Term, LinkedList<NumericalTerm>> profiles,
		int step) {
	for (LinkedList<NumericalTerm> profile : profiles.values()) {
		if (profile.size() < step + 1) {
			profile.addLast(profile.getLast());
		}
	}
}

private void logResult(
		Term initialResources,
		Term constraints,
		Map<Term, LinkedList<NumericalTerm>> profiles,
		boolean consistent) {
	if (!verbose) {
		return;
	}

	Logger.msg(name, "Profile consistent? " + consistent);
	Logger.incDepth();
	try {
		for (Term entry : initialResources.asCollection()) {
			Term resource = entry.getKey();
			Logger.msg(
					name,
					resource + " " + constraints.get(resource)
							+ profiles.get(resource));
		}
	} finally {
		Logger.decDepth();
	}
}