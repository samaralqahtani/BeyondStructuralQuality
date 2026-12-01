public Term apply( Term args ) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
	
	Set<Term> unsatGoals = new HashSet<>();
	
	for ( Term goal : goals ) {
		handleGoalProcessing(signatures, goal, unsatGoals);
	}

	return Term.set(unsatGoals);
}

private void handleGoalProcessing(SetTerm signatures, Term goal, Set<Term> unsatGoals) {
	if ( verbose >= 1 ) {
		Logger.msg(name, "Checking domain for: " + goal);
		Logger.incDepth();
	}
	
	Term goodSig = findMatchingSignature(signatures, goal);
	
	if ( goodSig != null ) {
		processGoalMatch(unsatGoals, goal, goodSig);
	} 
	
	if ( verbose >= 1 ) {
		Logger.decDepth();
	}
}

private Term findMatchingSignature(SetTerm signatures, Term goal) {
	for ( Term signature : signatures.asCollection() ) {
		Term match = checkSignatureMatch(signature, goal);
		if ( match != null ) {
			return match;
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

private void processGoalMatch(Set<Term> unsatGoals, Term goal, Term goodSig) {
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