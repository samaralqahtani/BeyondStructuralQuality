public Term apply( Term args ) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
	
	Set<Term> unsatGoals = new HashSet<>();
	
	for ( Term goal : goals ) {
		processGoal(signatures, goal, unsatGoals);
	}

	return Term.set(unsatGoals);
}

private void processGoal(SetTerm signatures, Term goal, Set<Term> unsatGoals) {
	if ( verbose >= 1 ) {
		Logger.msg(name, "Checking domain for: " + goal);
		Logger.incDepth();
	}
	
	Term matchingSignature = findFirstMatchingSignature(signatures, goal);
	
	if ( matchingSignature != null ) {
		handleSatisfiedGoal(unsatGoals, goal, matchingSignature);
	}
	
	if ( verbose >= 1 ) {
		Logger.decDepth();
	}
}

private Term findFirstMatchingSignature(SetTerm signatures, Term goal) {
	for ( Term signature : signatures.asCollection() ) {
		Term result = checkSignatureCompatibility(signature, goal);
		if ( result != null ) {
			return result;
		}
	}
	return null;
}

private Term checkSignatureCompatibility(Term signature, Term goal) {
	if ( signature instanceof TupleTerm && goal instanceof TupleTerm ) {
		return this.checkTuple(signature, goal);
	} else if ( signature instanceof KeyValueTerm && goal instanceof KeyValueTerm ) {
		return this.checkKeyValuePair(signature, goal);
	}
	return null;
}

private void handleSatisfiedGoal(Set<Term> unsatGoals, Term goal, Term matchingSignature) {
	if ( !goal.equals(matchingSignature) ) {
		Term query = Term.tuple(goal, matchingSignature);
		unsatGoals.add(query);
		if ( verbose >= 1 ) {
			Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\"");
		}
	} else if ( verbose >= 1 ) {
		Logger.msg(name, "nothing to do");
	}
}