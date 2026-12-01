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
    logCheckingMessage(goal);
    
    Term matchingSignature = findMatchingSignature(goal, signatures);
    
    if (matchingSignature != null) {
        handleMatchingSignature(goal, matchingSignature, unsatGoals);
    }

    logDepthDecrement();
}

private void logCheckingMessage(Term goal) {
    if (verbose >= 1) {
        Logger.msg(name, "Checking domain for: " + goal);
        Logger.incDepth();
    }
}

private void logDepthDecrement() {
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

private void handleMatchingSignature(Term goal, Term matchingSignature, Set<Term> unsatGoals) {
    if (!goal.equals(matchingSignature)) {
        Term query = Term.tuple(goal, matchingSignature);
        unsatGoals.add(query);
        logInferenceMessage(goal, matchingSignature);
    } else {
        logNothingToDoMessage();
    }
}

private void logInferenceMessage(Term goal, Term matchingSignature) {
    if (verbose >= 1) {
        Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\"");
    }
}

private void logNothingToDoMessage() {
    if (verbose >= 1) {
        Logger.msg(name, "nothing to do");
    }
}