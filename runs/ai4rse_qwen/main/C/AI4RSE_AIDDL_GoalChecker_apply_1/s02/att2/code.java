public Term apply( Term args ) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
	
	Set<Term> unsatGoals = new HashSet<>();
	
	for ( Term goal : goals ) {
		handleGoalChecking(goal, signatures, unsatGoals);
	}

	return Term.set(unsatGoals);
}

private void handleGoalChecking(Term goal, SetTerm signatures, Set<Term> unsatGoals) {
	if ( verbose >= 1 ) {
		Logger.msg(name, "Checking domain for: " + goal);
		Logger.incDepth();
	}
	
	try {
		Term goodSig = findMatchingSignature(signatures, goal);
		
		if ( goodSig != null ) {
			processGoalMatch(goal, goodSig, unsatGoals);
		} 
	} finally {
		if ( verbose >= 1 ) {
			Logger.decDepth();
		}
	}
}

private Term findMatchingSignature(SetTerm signatures, Term goal) {
	for ( Term signature : signatures.asCollection() ) {
		Term result = checkSignatureMatch(signature, goal);
		if ( result != null ) {
			return result;
		}
	}
	return null;
}

private Term checkSignatureMatch(Term signature, Term goal) {
	if ( signature instanceof TupleTerm && goal instanceof TupleTerm ) {
		return this.checkTuple(signature, goal);
	} else if ( signature instanceof KeyValueTerm && goal instanceof KeyValueTerm ) {
		return this.checkKeyValuePair(signature, goal);
	}
	return null;
}

private void processGoalMatch(Term goal, Term goodSig, Set<Term> unsatGoals) {
	if ( !goal.equals(goodSig) ) {
		Term query = Term.tuple(goal, goodSig);
		unsatGoals.add(query);
		if ( verbose >= 1 ) {
			Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + goodSig + "\"");
		}
	} else {
		if ( verbose >= 1 ) {
			Logger.msg(name, "nothing to do");
		}
	}
}