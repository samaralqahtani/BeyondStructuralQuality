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
    logCheckingStart(goal);
    
    try {
        Term matchingSignature = findMatchingSignature(goal, signatures);
        
        if (matchingSignature != null) {
            handleSatisfiedGoal(goal, matchingSignature, unsatisfiedGoals);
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

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        Term result = checkSignatureMatch(signature, goal);
        if (result != null) {
            return result;
        }
    }
    return null;
}

private Term checkSignatureMatch(Term signature, Term goal) {
    if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
        return this.checkTuple(signature, goal);
    } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
        return this.checkKeyValuePair(signature, goal);
    }
    return null;
}

private void handleSatisfiedGoal(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
    if (!goal.equals(matchingSignature)) {
        Term query = Term.tuple(goal, matchingSignature);
        unsatisfiedGoals.add(query);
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