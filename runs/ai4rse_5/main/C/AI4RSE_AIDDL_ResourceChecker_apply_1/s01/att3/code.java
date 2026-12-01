private static final Term RESOURCE = Term.sym("resource");
private static final Term MIN = Term.sym("min");
private static final Term MAX = Term.sym("max");
private static final Term ADD = Term.sym("+");
private static final Term SUBTRACT = Term.sym("-");
private static final Term ASSIGN = Term.sym("=");

private static final Map<Term, ResourceChange> RESOURCE_CHANGES =
		createResourceChanges();

@Override
public Term apply(Term args) {
	CollectionTerm initialResources = args.get(0).asCollection();
	ListTerm plan = args.get(1).asList();
	Term constraints = args.get(2);
	SetTerm operators = args.get(3).asSet();

	PlanEvaluation evaluation =
			new PlanEvaluation(initialResources, constraints, operators);
	return Term.bool(evaluation.evaluate(plan));
}

private static Map<Term, ResourceChange> createResourceChanges() {
	Map<Term, ResourceChange> changes = new HashMap<>();
	changes.put(ADD, (current, value) -> current.add(value));
	changes.put(SUBTRACT, (current, value) -> current.sub(value));
	changes.put(ASSIGN, (current, value) -> value);
	return changes;
}

private static NumericalTerm applyResourceChange(
		NumericalTerm current,
		Term change) {

	ResourceChange operation = RESOURCE_CHANGES.get(change.get(0));
	if (operation == null) {
		throw new IllegalArgumentException(
				"Unsupported resource change " + change + ".\n"
				+ "\tUse (= n), (+ n), or (- n) to set, increase, or "
				+ "decrease current value to/by numerical n.");
	}
	return operation.apply(current, change.get(1).asNum());
}

private interface ResourceChange {
	NumericalTerm apply(NumericalTerm current, NumericalTerm value);
}

private static final class ResourceState {
	private final NumericalTerm minimum;
	private final NumericalTerm maximum;
	private final LinkedList<NumericalTerm> profile = new LinkedList<>();

	private ResourceState(
			NumericalTerm initialValue,
			NumericalTerm minimum,
			NumericalTerm maximum) {

		this.minimum = minimum;
		this.maximum = maximum;
		profile.add(initialValue);
	}
}

private final class PlanEvaluation {
	private final CollectionTerm initialResources;
	private final Term constraints;
	private final SetTerm operators;
	private final Map<Term, ResourceState> resources = new HashMap<>();

	private boolean consistent = true;
	private int step;

	private PlanEvaluation(
			CollectionTerm initialResources,
			Term constraints,
			SetTerm operators) {

		this.initialResources = initialResources;
		this.constraints = constraints;
		this.operators = operators;

		java.util.stream.StreamSupport
				.stream(initialResources.spliterator(), false)
				.forEach(this::initializeResource);
	}

	private void initializeResource(Term entry) {
		if (verbose) {
			Logger.msg(name, "Setting initial resource state: " + entry);
		}

		Term resource = entry.getKey();
		Term bounds = constraints.get(resource);
		resources.put(
				resource,
				new ResourceState(
						entry.getValue().asNum(),
						bounds.get(MIN).asNum(),
						bounds.get(MAX).asNum()));
	}

	private boolean evaluate(ListTerm plan) {
		java.util.stream.StreamSupport
				.stream(plan.spliterator(), false)
				.forEach(this::applyAction);

		logResult();
		return consistent;
	}

	private void applyAction(Term action) {
		step++;

		java.util.stream.StreamSupport
				.stream(operators.spliterator(), false)
				.flatMap(operator -> match(operator, action))
				.findFirst()
				.ifPresent(this::applyOperator);
	}

	private java.util.stream.Stream<Term> match(Term operator, Term action) {
		Substitution substitution =
				operator.get(PlanningTerm.Name).match(action);

		return substitution == null
				? java.util.stream.Stream.empty()
				: java.util.stream.Stream.of(operator.substitute(substitution));
	}

	private void applyOperator(Term operator) {
		CollectionTerm usages = operator
				.getOrDefault(RESOURCE, Term.set())
				.asCollection();

		java.util.stream.StreamSupport
				.stream(usages.spliterator(), false)
				.forEach(usage -> applyUsage(operator, usage));

		resources.values().forEach(this::advanceResource);
	}

	private void applyUsage(Term operator, Term usage) {
		Term resource = usage.getKey();
		ResourceState state = resources.get(resource);

		if (state == null) {
			throw new IllegalArgumentException(
					"Resource " + resource + " used in action:\n"
					+ operator
					+ "\nnot part of initial resource setting.");
		}

		NumericalTerm current = applyResourceChange(
				state.profile.getLast(),
				usage.getValue());

		state.profile.addLast(current);
		consistent &= !current.greaterThan(state.maximum)
				&& !current.lessThan(state.minimum);
	}

	private void advanceResource(ResourceState state) {
		if (state.profile.size() < step + 1) {
			state.profile.addLast(state.profile.getLast());
		}
	}

	private void logResult() {
		if (!verbose) {
			return;
		}

		Logger.msg(name, "Profile consistent? " + consistent);
		Logger.incDepth();
		try {
			java.util.stream.StreamSupport
					.stream(initialResources.spliterator(), false)
					.forEach(this::logResource);
		} finally {
			Logger.decDepth();
		}
	}

	private void logResource(Term entry) {
		Term resource = entry.getKey();
		Logger.msg(
				name,
				resource + " "
				+ constraints.get(resource)
				+ resources.get(resource).profile);
	}
}