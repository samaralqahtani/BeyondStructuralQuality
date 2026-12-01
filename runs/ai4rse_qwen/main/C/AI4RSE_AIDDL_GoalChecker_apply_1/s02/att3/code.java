public Term apply( Term args ) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
	
	Set<Term> unsatGoals = new HashSet<>();
	
	for ( Term goal : goals ) {
		processGoal(goal, signatures, unsatGoals);
	}

	return Term.set(unsatGoals);
}

private void processGoal(Term goal, SetTerm signatures, Set<Term> unsatGoals) {
	logCheckingStart(goal);
	
	try {
		Term matchingSignature = findFirstMatchingSignature(signatures, goal);
		
		if (matchingSignature != null) {
			handleMatchingSignature(goal, matchingSignature, unsatGoals);
		}
	} finally {
		logCheckingEnd();
	}
}

private void logCheckingStart(Term goal) {
	if (verbose >= 1) {
		Logger.msg(name, "Checking domain for: " + goal);
		Logger.incDepth();
	}
}

private void logCheckingEnd() {
	if (verbose >= 1) {
		Logger.decDepth();
	}
}

private Term findFirstMatchingSignature(SetTerm signatures, Term goal) {
	for (Term signature : signatures.asCollection()) {
		Term matchResult = checkSignatureCompatibility(signature, goal);
		if (matchResult != null) {
			return matchResult;
		}
	}
	return null;
}

private Term checkSignatureCompatibility(Term signature, Term goal) {
	if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
		return checkTuple(signature, goal);
	} else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
		return checkKeyValuePair(signature, goal);
	}
	return null;
}

private void handleMatchingSignature(Term goal, Term matchingSignature, Set<Term> unsatGoals) {
	if (!goal.equals(matchingSignature)) {
		Term query = Term.tuple(goal, matchingSignature);
		unsatGoals.add(query);
		logInferenceNeeded(goal, matchingSignature);
	} else {
		logNothingToDo();
	}
}

private void logInferenceNeeded(Term goal, Term matchingSignature) {
	if (verbose >= 1) {
		Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\"");
	}
}

private void logNothingToDo() {
	if (verbose >= 1) {
		Logger.msg(name, "nothing to do");
	}
}