@Override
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

	for (Term entry : initialResources) {
		if (verbose) {
			Logger.msg(name, "Setting initial resource state: " + entry);
		}

		Term resource = entry.getKey();
		LinkedList<NumericalTerm> profile = new LinkedList<>();
		profile.add(entry.getValue().asNum());
		resourceProfiles.put(resource, profile);

		Term resourceConstraints = constraints.get(resource);
		minimumValues.put(resource, resourceConstraints.get(Term.sym("min")).asNum());
		maximumValues.put(resource, resourceConstraints.get(Term.sym("max")).asNum());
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
		Term operator = findMatchingOperator(action, operators);

		if (operator != null) {
			if (!applyResourceChanges(
					operator,
					resourceProfiles,
					minimumValues,
					maximumValues)) {
				consistent = false;
			}
			advanceUnusedResources(resourceProfiles, step);
		}
	}

	return consistent;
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
		Term operator,
		Map<Term, LinkedList<NumericalTerm>> resourceProfiles,
		Map<Term, NumericalTerm> minimumValues,
		Map<Term, NumericalTerm> maximumValues) {

	boolean consistent = true;
	CollectionTerm resourceUsages = operator
			.getOrDefault(Term.sym("resource"), Term.set())
			.asCollection();

	for (Term resourceUsage : resourceUsages) {
		Term resource = resourceUsage.getKey();
		LinkedList<NumericalTerm> profile = resourceProfiles.get(resource);

		if (profile == null) {
			throw new IllegalArgumentException(
					"Resource " + resource + " used in action:\n"
					+ operator
					+ "\nnot part of initial resource setting.");
		}

		NumericalTerm currentValue = applyChange(
				profile.getLast(),
				resourceUsage.getValue());

		if (isOutsideBounds(
				currentValue,
				minimumValues.get(resource),
				maximumValues.get(resource))) {
			consistent = false;
		}

		profile.addLast(currentValue);
	}

	return consistent;
}

private NumericalTerm applyChange(NumericalTerm currentValue, Term change) {
	Term operation = change.get(0);
	NumericalTerm value = change.get(1).asNum();

	if (operation.equals(Term.sym("+"))) {
		return currentValue.add(value);
	}
	if (operation.equals(Term.sym("-"))) {
		return currentValue.sub(value);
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
					resource + " "
					+ constraints.get(resource)
					+ resourceProfiles.get(resource));
		}
	} finally {
		Logger.decDepth();
	}
}