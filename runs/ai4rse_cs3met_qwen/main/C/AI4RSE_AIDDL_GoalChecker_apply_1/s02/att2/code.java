public Term apply( Term args ) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
	
	Set<Term> unsatGoals = new HashSet<>();
	
	for ( Term goal : goals ) {
		logVerboseMessage("Checking domain for: " + goal, true);
		
		Term goodSig = findMatchingSignature(signatures, goal);
		
		if ( goodSig != null ) {
			processGoalMatch(goal, goodSig, unsatGoals);
		} 
		
		logVerboseMessage(null, false);
	}

	return Term.set(unsatGoals);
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
		logVerboseMessage("need inference to get from \"" + goal + "\" to \"" + goodSig + "\"", true);
	} else {
		logVerboseMessage("nothing to do", true);
	}
}

private void logVerboseMessage(String message, boolean incDepth) {
	if ( verbose >= 1 ) {
		if (message != null) {
			Logger.msg(name, message);
		}
		if (incDepth) {
			Logger.incDepth();
		} else {
			Logger.decDepth();
		}
	}
}