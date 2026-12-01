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
	if ( verbose >= 1 ) {
		Logger.msg(name, "Checking domain for: " + goal);
		Logger.incDepth();
	}
	
	Term goodSig = findMatchingSignature(signatures, goal);
	
	if ( goodSig != null ) {
		handleSatisfiedGoal(goal, goodSig, unsatGoals);
	} else {
		if ( verbose >= 1 ) {
			Logger.msg(name, "no matching signature found");
		}
	}
	
	if ( verbose >= 1 ) {
		Logger.decDepth();
	}
}

private Term findMatchingSignature(SetTerm signatures, Term goal) {
	for ( Term signature : signatures.asCollection() ) {
		Term matchedSignature = checkSignatureMatch(signature, goal);
		if ( matchedSignature != null ) {
			return matchedSignature;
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

private void handleSatisfiedGoal(Term goal, Term goodSig, Set<Term> unsatGoals) {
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