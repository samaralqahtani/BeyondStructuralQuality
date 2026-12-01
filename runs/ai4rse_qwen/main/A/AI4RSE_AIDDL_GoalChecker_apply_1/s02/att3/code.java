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
    
    try {
        Term matchingSignature = findMatchingSignature(goal, signatures);
        
        if ( matchingSignature != null ) {
            handleSatisfiedGoal(goal, matchingSignature, unsatGoals);
        } 
    } finally {
        if ( verbose >= 1 ) {
            Logger.decDepth();
        }
    }
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for ( Term signature : signatures.asCollection() ) {
        Term match = checkSignatureCompatibility(signature, goal);
        if ( match != null ) {
            return match;
        }
    }
    return null;
}

private Term checkSignatureCompatibility(Term signature, Term goal) {
    if ( signature instanceof TupleTerm && goal instanceof TupleTerm ) {
        return checkTuple(signature, goal);
    } 
    if ( signature instanceof KeyValueTerm && goal instanceof KeyValueTerm ) {
        return checkKeyValuePair(signature, goal);
    }
    return null;
}

private void handleSatisfiedGoal(Term goal, Term matchingSignature, Set<Term> unsatGoals) {
    if ( goal.equals(matchingSignature) ) {
        logMessage("nothing to do");
        return;
    }
    
    Term query = Term.tuple(goal, matchingSignature);
    unsatGoals.add(query);
    logMessage("need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\"");
}

private void logMessage(String message) {
    if ( verbose >= 1 ) {
        Logger.msg(name, message);
    }
}