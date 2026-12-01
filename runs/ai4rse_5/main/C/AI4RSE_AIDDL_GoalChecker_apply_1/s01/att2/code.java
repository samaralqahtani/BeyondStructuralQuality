public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	CollectionTerm signatures = args.get(PlanningTerm.Signatures).asSet().asCollection();
	Set<Term> unsatisfiedGoals = new HashSet<>();

	for (Term goal : goals) {
		boolean loggingEnabled = verbose >= 1;
		if (loggingEnabled) {
			Logger.msg(name, "Checking domain for: " + goal);
			Logger.incDepth();
		}

		try {
			Term matchingSignature = findMatchingSignature(goal, signatures);
			if (matchingSignature == null) {
				continue;
			}

			String message;
			if (goal.equals(matchingSignature)) {
				message = "nothing to do";
			} else {
				unsatisfiedGoals.add(Term.tuple(goal, matchingSignature));
				message = "need inference to get from \"" + goal
						+ "\" to \"" + matchingSignature + "\"";
			}

			if (loggingEnabled) {
				Logger.msg(name, message);
			}
		} finally {
			if (loggingEnabled) {
				Logger.decDepth();
			}
		}
	}

	return Term.set(unsatisfiedGoals);
}

private Term findMatchingSignature(Term goal, CollectionTerm signatures) {
	for (Term signature : signatures) {
		if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
			Term match = checkTuple(signature, goal);
			if (match != null) {
				return match;
			}
		} else if (signature instanceof KeyValueTerm
				&& goal instanceof KeyValueTerm) {
			Term match = checkKeyValuePair(signature, goal);
			if (match != null) {
				return match;
			}
		}
	}

	return null;
}