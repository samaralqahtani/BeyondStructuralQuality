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
	logCheckStarted(goal);

	try {
		Term matchingSignature = findMatchingSignature(goal, signatures);
		recordRequiredInference(goal, matchingSignature, unsatisfiedGoals);
	} finally {
		logCheckCompleted();
	}
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
	if (goal instanceof TupleTerm) {
		return findTupleSignature(goal, signatures);
	}
	if (goal instanceof KeyValueTerm) {
		return findKeyValueSignature(goal, signatures);
	}
	return null;
}

private Term findTupleSignature(Term goal, SetTerm signatures) {
	for (Term signature : signatures) {
		if (signature instanceof TupleTerm) {
			Term match = checkTuple(signature, goal);
			if (match != null) {
				return match;
			}
		}
	}
	return null;
}

private Term findKeyValueSignature(Term goal, SetTerm signatures) {
	for (Term signature : signatures) {
		if (signature instanceof KeyValueTerm) {
			Term match = checkKeyValuePair(signature, goal);
			if (match != null) {
				return match;
			}
		}
	}
	return null;
}

private void recordRequiredInference(
		Term goal,
		Term matchingSignature,
		Set<Term> unsatisfiedGoals) {
	if (matchingSignature == null) {
		return;
	}
	if (goal.equals(matchingSignature)) {
		log("nothing to do");
		return;
	}

	unsatisfiedGoals.add(Term.tuple(goal, matchingSignature));
	log("need inference to get from \"" + goal
			+ "\" to \"" + matchingSignature + "\"");
}

private void logCheckStarted(Term goal) {
	if (verbose >= 1) {
		Logger.msg(name, "Checking domain for: " + goal);
		Logger.incDepth();
	}
}

private void logCheckCompleted() {
	if (verbose >= 1) {
		Logger.decDepth();
	}
}

private void log(String message) {
	if (verbose >= 1) {
		Logger.msg(name, message);
	}
}