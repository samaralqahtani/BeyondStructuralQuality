public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
	Set<Term> unsatisfiedGoals = new HashSet<>();

	for (Term goal : goals) {
		checkGoal(goal, signatures, unsatisfiedGoals);
	}

	return Term.set(unsatisfiedGoals);
}

private void checkGoal(Term goal, SetTerm signatures, Set<Term> unsatisfiedGoals) {
	boolean loggingEnabled = verbose >= 1;

	if (loggingEnabled) {
		Logger.msg(name, "Checking domain for: " + goal);
		Logger.incDepth();
	}

	try {
		Term matchingSignature = findMatchingSignature(goal, signatures);
		if (matchingSignature == null) {
			return;
		}

		if (goal.equals(matchingSignature)) {
			logIfEnabled("nothing to do");
			return;
		}

		unsatisfiedGoals.add(Term.tuple(goal, matchingSignature));
		logIfEnabled("need inference to get from \"" + goal
				+ "\" to \"" + matchingSignature + "\"");
	} finally {
		if (loggingEnabled) {
			Logger.decDepth();
		}
	}
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
	for (Term signature : signatures.asCollection()) {
		Term match = matchSignature(signature, goal);
		if (match != null) {
			return match;
		}
	}
	return null;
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

private void logIfEnabled(String message) {
	if (verbose >= 1) {
		Logger.msg(name, message);
	}
}