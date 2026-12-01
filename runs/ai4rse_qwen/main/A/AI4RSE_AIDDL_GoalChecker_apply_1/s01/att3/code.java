public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
    
    Set<Term> unsatGoals = new HashSet<>();
    
    for (Term goal : goals) {
        processGoal(goal, signatures, unsatGoals);
    }

    return Term.set(unsatGoals);
}

private void processGoal(Term goal, SetTerm signatures, Set<Term> unsatGoals) {
    if (verbose >= 1) {
        Logger.msg(name, "Checking domain for: " + goal);
        Logger.incDepth();
    }
    
    try {
        Term goodSig = findMatchingSignature(goal, signatures);
        
        if (goodSig != null) {
            handleMatchingSignature(goal, goodSig, unsatGoals);
        }
    } finally {
        if (verbose >= 1) {
            Logger.decDepth();
        }
    }
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        Term match = checkSignatureTypeMatch(signature, goal);
        if (match != null) {
            return match;
        }
    }
    return null;
}

private Term checkSignatureTypeMatch(Term signature, Term goal) {
    if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
        return checkTuple(signature, goal);
    }
    
    if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
        return checkKeyValuePair(signature, goal);
    }
    
    return null;
}

private void handleMatchingSignature(Term goal, Term goodSig, Set<Term> unsatGoals) {
    if (!goal.equals(goodSig)) {
        unsatGoals.add(Term.tuple(goal, goodSig));
        logInferenceNeeded(goal, goodSig);
    } else {
        logNothingToDo();
    }
}

private void logInferenceNeeded(Term goal, Term goodSig) {
    if (verbose >= 1) {
        Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + goodSig + "\"");
    }
}

private void logNothingToDo() {
    if (verbose >= 1) {
        Logger.msg(name, "nothing to do");
    }
}