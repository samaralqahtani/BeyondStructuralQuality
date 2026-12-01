public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
	Set<Term> unsatisfiedGoals = new HashSet<>();
	boolean loggingEnabled = verbose >= 1;

	for (Term goal : goals) {
		if (loggingEnabled) {
			Logger.msg(name, "Checking domain for: " + goal);
			Logger.incDepth();
		}

		Term matchingSignature = findMatchingSignature(goal, signatures);

		if (matchingSignature != null) {
			if (goal.equals(matchingSignature)) {
				if (loggingEnabled) {
					Logger.msg(name, "nothing to do");
				}
			} else {
				unsatisfiedGoals.add(Term.tuple(goal, matchingSignature));

				if (loggingEnabled) {
					Logger.msg(name, "need inference to get from \"" + goal
							+ "\" to \"" + matchingSignature + "\"");
				}
			}
		}

		if (loggingEnabled) {
			Logger.decDepth();
		}
	}

	return Term.set(unsatisfiedGoals);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
	for (Term signature : signatures.asCollection()) {
		Term match = null;

		if (goal instanceof TupleTerm && signature instanceof TupleTerm) {
			match = checkTuple(signature, goal);
		} else if (goal instanceof KeyValueTerm
				&& signature instanceof KeyValueTerm) {
			match = checkKeyValuePair(signature, goal);
		}

		if (match != null) {
			return match;
		}
	}

	return null;
}