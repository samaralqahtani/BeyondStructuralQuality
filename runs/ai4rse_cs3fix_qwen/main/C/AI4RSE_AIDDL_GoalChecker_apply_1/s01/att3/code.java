public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
    Set<Term> unsatisfiedGoals = new HashSet<>();

    for (Term goal : goals) {
        processGoal(goal, signatures, unsatisfiedGoals);
    }

    return Term.set(unsatisfiedGoals);
}

private void processGoal(Term goal, SetTerm signatures, Set<Term> unsatisfiedGoals) {
    if (verbose >= 1) {
        Logger.msg(name, "Checking domain for: " + goal);
        Logger.incDepth();
    }

    try {
        Term matchingSignature = findMatchingSignature(goal, signatures);
        
        if (matchingSignature != null) {
            handleGoalResult(goal, matchingSignature, unsatisfiedGoals);
        }
    } finally {
        if (verbose >= 1) {
            Logger.decDepth();
        }
    }
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        Term result = checkSignatureCompatibility(signature, goal);
        if (result != null) {
            return result;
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

private void handleGoalResult(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
    if (!goal.equals(matchingSignature)) {
        unsatisfiedGoals.add(Term.tuple(goal, matchingSignature));
        logIfVerbose("need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\"");
    } else {
        logIfVerbose("nothing to do");
    }
}

private void logIfVerbose(String message) {
    if (verbose >= 1) {
        Logger.msg(name, message);
    }
}