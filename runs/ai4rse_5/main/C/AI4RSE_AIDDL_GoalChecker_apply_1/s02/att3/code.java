public Term apply(Term args) {
	return checkGoals(
			args.get(PlanningTerm.Goal).asSet(),
			args.get(PlanningTerm.Signatures).asSet());
}

private Term checkGoals(SetTerm goals, SetTerm signatures) {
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
	beginGoalCheck(goal);

	try {
		addInferenceRequirement(
				goal,
				findMatchingSignature(goal, signatures),
				unsatisfiedGoals);
	} finally {
		endGoalCheck();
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
	for (Term signature : signatures.asCollection()) {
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
	for (Term signature : signatures.asCollection()) {
		if (signature instanceof KeyValueTerm) {
			Term match = checkKeyValuePair(signature, goal);
			if (match != null) {
				return match;
			}
		}
	}
	return null;
}

private void addInferenceRequirement(
		Term goal,
		Term matchingSignature,
		Set<Term> unsatisfiedGoals) {
	if (matchingSignature == null) {
		return;
	}
	if (goal.equals(matchingSignature)) {
		logNothingToDo();
		return;
	}

	unsatisfiedGoals.add(Term.tuple(goal, matchingSignature));
	logInferenceRequirement(goal, matchingSignature);
}

private void beginGoalCheck(Term goal) {
	if (verbose >= 1) {
		Logger.msg(name, "Checking domain for: " + goal);
		Logger.incDepth();
	}
}

private void endGoalCheck() {
	if (verbose >= 1) {
		Logger.decDepth();
	}
}

private void logNothingToDo() {
	if (verbose >= 1) {
		Logger.msg(name, "nothing to do");
	}
}

private void logInferenceRequirement(Term goal, Term matchingSignature) {
	if (verbose >= 1) {
		Logger.msg(
				name,
				"need inference to get from \"" + goal
						+ "\" to \"" + matchingSignature + "\"");
	}
}