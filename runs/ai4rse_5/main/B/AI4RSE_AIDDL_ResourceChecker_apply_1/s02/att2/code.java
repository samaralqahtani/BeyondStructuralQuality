public Term apply(Term args) {
	CollectionTerm initialResources = args.get(0).asCollection();
	ListTerm plan = args.get(1).asList();
	Term constraints = args.get(2);
	SetTerm operators = args.get(3).asSet();

	ResourceProfiles profiles = new ResourceProfiles(initialResources, constraints);

	int step = 0;
	for (Term action : plan) {
		profiles.applyAction(action, operators, ++step);
	}

	logResult(initialResources, constraints, profiles);
	return Term.bool(profiles.isConsistent());
}

private void logResult(
		CollectionTerm initialResources,
		Term constraints,
		ResourceProfiles profiles) {
	if (!verbose) {
		return;
	}

	Logger.msg(name, "Profile consistent? " + profiles.isConsistent());
	Logger.incDepth();
	for (Term entry : initialResources) {
		Term resource = entry.getKey();
		Logger.msg(
				name,
				resource + " " + constraints.get(resource) + profiles.getProfile(resource));
	}
	Logger.decDepth();
}

private final class ResourceProfiles {
	private final Map<Term, LinkedList<NumericalTerm>> profiles =
			new HashMap<Term, LinkedList<NumericalTerm>>();
	private final Map<Term, NumericalTerm> minimumValues =
			new HashMap<Term, NumericalTerm>();
	private final Map<Term, NumericalTerm> maximumValues =
			new HashMap<Term, NumericalTerm>();

	private boolean consistent = true;

	private ResourceProfiles(CollectionTerm initialResources, Term constraints) {
		for (Term entry : initialResources) {
			initializeResource(entry, constraints);
		}
	}

	private void initializeResource(Term entry, Term constraints) {
		if (verbose) {
			Logger.msg(name, "Setting initial resource state: " + entry);
		}

		Term resource = entry.getKey();
		LinkedList<NumericalTerm> profile = new LinkedList<NumericalTerm>();
		profile.add((NumericalTerm) entry.getValue());
		profiles.put(resource, profile);

		Term resourceConstraints = constraints.get(resource);
		minimumValues.put(resource, resourceConstraints.get(Term.sym("min")).asNum());
		maximumValues.put(resource, resourceConstraints.get(Term.sym("max")).asNum());
	}

	private void applyAction(Term action, SetTerm operators, int step) {
		for (Term operator : operators) {
			Substitution substitution = operator.get(PlanningTerm.Name).match(action);
			if (substitution != null) {
				applyOperator(operator.substitute(substitution));
				advanceUnusedResources(step);
				return;
			}
		}
	}

	private void applyOperator(Term operator) {
		CollectionTerm resourceUsages = operator
				.getOrDefault(Term.sym("resource"), Term.set())
				.asCollection();

		for (Term resourceUsage : resourceUsages) {
			applyResourceUsage(resourceUsage, operator);
		}
	}

	private void applyResourceUsage(Term resourceUsage, Term operator) {
		Term resource = resourceUsage.getKey();
		LinkedList<NumericalTerm> profile = profiles.get(resource);

		if (profile == null) {
			throw new IllegalArgumentException(
					"Resource " + resource + " used in action:\n" + operator
							+ "\nnot part of initial resource setting.");
		}

		NumericalTerm currentValue = profile.getLast();
		NumericalTerm updatedValue =
				applyChange(currentValue, resourceUsage.getValue());

		if (isOutsideLimits(resource, updatedValue)) {
			consistent = false;
		}

		profile.addLast(updatedValue);
	}

	private NumericalTerm applyChange(NumericalTerm currentValue, Term change) {
		Term operation = change.get(0);
		NumericalTerm value = (NumericalTerm) change.get(1);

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
						+ "\tUse (= n), (+ n), or (- n) to set, increase, "
						+ "or decrease current value to/by numerical n.");
	}

	private boolean isOutsideLimits(Term resource, NumericalTerm value) {
		return value.greaterThan(maximumValues.get(resource))
				|| value.lessThan(minimumValues.get(resource));
	}

	private void advanceUnusedResources(int step) {
		for (LinkedList<NumericalTerm> profile : profiles.values()) {
			if (profile.size() < step + 1) {
				profile.addLast(profile.getLast());
			}
		}
	}

	private LinkedList<NumericalTerm> getProfile(Term resource) {
		return profiles.get(resource);
	}

	private boolean isConsistent() {
		return consistent;
	}
}