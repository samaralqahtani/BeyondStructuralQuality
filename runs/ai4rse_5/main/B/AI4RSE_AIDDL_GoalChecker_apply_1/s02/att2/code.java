public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
	Set<Term> unsatisfiedGoals = new HashSet<>();

	for (Term goal : goals) {
		checkGoal(goal, signatures, unsatisfiedGoals);
	}

	return Term.set(unsatisfiedGoals);
}

private void checkGoal(
		Term goal,
		SetTerm signatures,
		Set<Term> unsatisfiedGoals) {

	logStart(goal);
	try {
		java.util.Optional.ofNullable(findMatchingSignature(goal, signatures))
			.ifPresent(signature -> handleMatch(goal, signature, unsatisfiedGoals));
	} finally {
		logEnd();
	}
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
	return java.util.stream.StreamSupport
		.stream(signatures.asCollection().spliterator(), false)
		.map(signature -> matchSignature(signature, goal))
		.filter(java.util.Objects::nonNull)
		.findFirst()
		.orElse(null);
}

private Term matchSignature(Term signature, Term goal) {
	if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
		return checkTuple(signature, goal);
	}
	if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
		return checkKeyValuePair(signature, goal);
	}
	return null;
}

private void handleMatch(
		Term goal,
		Term signature,
		Set<Term> unsatisfiedGoals) {

	java.util.Optional<Term> query = java.util.Optional.of(signature)
		.filter(match -> !goal.equals(match))
		.map(match -> Term.tuple(goal, match));

	query.ifPresent(unsatisfiedGoals::add);
	logMatch(goal, signature, query.isPresent());
}

private void logStart(final Term goal) {
	runWhenVerbose(() -> {
		Logger.msg(name, "Checking domain for: " + goal);
		Logger.incDepth();
	});
}

private void logEnd() {
	runWhenVerbose(Logger::decDepth);
}

private void logMatch(final Term goal, final Term signature, final boolean inferenceNeeded) {
	runWhenVerbose(() -> Logger.msg(
		name,
		inferenceNeeded
			? "need inference to get from \"" + goal + "\" to \"" + signature + "\""
			: "nothing to do"));
}

private void runWhenVerbose(Runnable action) {
	if (verbose >= 1) {
		action.run();
	}
}