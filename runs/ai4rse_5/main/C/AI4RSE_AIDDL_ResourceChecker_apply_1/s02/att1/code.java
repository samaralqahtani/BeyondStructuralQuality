public Term apply(Term args) {
	CollectionTerm initialResources = args.get(0).asCollection();
	ListTerm plan = args.get(1).asList();
	Term constraints = args.get(2);
	SetTerm operators = args.get(3).asSet();

	Map<Term, LinkedList<NumericalTerm>> resourceProfiles = new HashMap<>();
	Map<Term, NumericalTerm> minimumValues = new HashMap<>();
	Map<Term, NumericalTerm> maximumValues = new HashMap<>();

	initializeResources(
			initialResources,
			constraints,
			resourceProfiles,
			minimumValues,
			maximumValues);

	boolean consistent = checkPlan(
			plan,
			operators,
			resourceProfiles,
			minimumValues,
			maximumValues);

	logResult(initialResources, constraints, resourceProfiles, consistent);
	return Term.bool(consistent);
}

private void initializeResources(
		CollectionTerm initialResources,
		Term constraints,
		Map<Term, LinkedList<NumericalTerm>> resourceProfiles,
		Map<Term, NumericalTerm> minimumValues,
		Map<Term, NumericalTerm> maximumValues) {

	Term minimumKey = Term.sym("min");
	Term maximumKey = Term.sym("max");

	for (Term entry : initialResources) {
		if (verbose) {
			Logger.msg(name, "Setting initial resource state: " + entry);
		}

		Term resource = entry.getKey();
		LinkedList<NumericalTerm> profile = new LinkedList<>();
		profile.add((NumericalTerm) entry.getValue());
		resourceProfiles.put(resource, profile);

		Term resourceConstraints = constraints.get(resource);
		minimumValues.put(resource, resourceConstraints.get(minimumKey).asNum());
		maximumValues.put(resource, resourceConstraints.get(maximumKey).asNum());
	}
}

private boolean checkPlan(
		ListTerm plan,
		SetTerm operators,
		Map<Term, LinkedList<NumericalTerm>> resourceProfiles,
		Map<Term, NumericalTerm> minimumValues,
		Map<Term, NumericalTerm> maximumValues) {

	boolean consistent = true;
	int step = 0;

	for (Term action : plan) {
		step++;
		if (!applyMatchingOperator(
				action,
				operators,
				step,
				resourceProfiles,
				minimumValues,
				maximumValues)) {
			consistent = false;
		}
	}

	return consistent;
}

private boolean applyMatchingOperator(
		Term action,
		SetTerm operators,
		int step,
		Map<Term, LinkedList<NumericalTerm>> resourceProfiles,
		Map<Term, NumericalTerm> minimumValues,
		Map<Term, NumericalTerm> maximumValues) {

	for (Term operator : operators) {
		Substitution substitution = operator.get(PlanningTerm.Name).match(action);
		if (substitution == null) {
			continue;
		}

		Term substitutedOperator = operator.substitute(substitution);
		boolean consistent = applyResourceChanges(
				substitutedOperator,
				resourceProfiles,
				minimumValues,
				maximumValues);

		advanceUnusedResources(resourceProfiles, step);
		return consistent;
	}

	return true;
}

private boolean applyResourceChanges(
		Term operator,
		Map<Term, LinkedList<NumericalTerm>> resourceProfiles,
		Map<Term, NumericalTerm> minimumValues,
		Map<Term, NumericalTerm> maximumValues) {

	boolean consistent = true;
	Term resourceKey = Term.sym("resource");

	for (Term usage : operator.getOrDefault(resourceKey, Term.set()).asCollection()) {
		Term resource = usage.getKey();
		LinkedList<NumericalTerm> profile = resourceProfiles.get(resource);

		if (profile == null) {
			throw new IllegalArgumentException(
					"Resource " + resource + " used in action:\n" + operator
							+ "\nnot part of initial resource setting.");
		}

		NumericalTerm current = applyChange(profile.getLast(), usage.getValue());
		profile.addLast(current);

		if (isOutsideBounds(
				current,
				minimumValues.get(resource),
				maximumValues.get(resource))) {
			consistent = false;
		}
	}

	return consistent;
}

private NumericalTerm applyChange(NumericalTerm current, Term change) {
	Term operation = change.get(0);
	NumericalTerm value = (NumericalTerm) change.get(1);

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
					+ "\tUse (= n), (+ n), or (- n) to set, increase, or decrease "
					+ "current value to/by numerical n.");
}

private boolean isOutsideBounds(
		NumericalTerm value,
		NumericalTerm minimum,
		NumericalTerm maximum) {

	return value.greaterThan(maximum) || value.lessThan(minimum);
}

private void advanceUnusedResources(
		Map<Term, LinkedList<NumericalTerm>> resourceProfiles,
		int step) {

	for (LinkedList<NumericalTerm> profile : resourceProfiles.values()) {
		if (profile.size() < step + 1) {
			profile.addLast(profile.getLast());
		}
	}
}

private void logResult(
		CollectionTerm initialResources,
		Term constraints,
		Map<Term, LinkedList<NumericalTerm>> resourceProfiles,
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
					resource + " " + constraints.get(resource) + resourceProfiles.get(resource));
		}
	} finally {
		Logger.decDepth();
	}
}