public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
    Set<Term> unsatGoals = new HashSet<>();

    for (Term goal : goals) {
        handleGoal(goal, signatures, unsatGoals);
    }

    return Term.set(unsatGoals);
}

private void handleGoal(Term goal, SetTerm signatures, Set<Term> unsatGoals) {
    logVerbose(1, "Checking domain for: " + goal, false);
    Term goodSig = findMatchingSignature(goal, signatures);

    if (goodSig != null) {
        processGoal(goal, goodSig, unsatGoals);
    } else {
        logVerbose(1, "nothing to do", false);
    }
    logVerbose(1, null, true); // Decrease depth
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    return signatures.asCollection().stream()
            .map(signature -> checkSignatureMatch(signature, goal))
            .filter(Objects::nonNull)
            .findFirst()
            .orElse(null);
}

private Term checkSignatureMatch(Term signature, Term goal) {
    if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
        return checkTuple(signature, goal);
    } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
        return checkKeyValuePair(signature, goal);
    }
    return null;
}

private void processGoal(Term goal, Term goodSig, Set<Term> unsatGoals) {
    if (!goal.equals(goodSig)) {
        Term query = Term.tuple(goal, goodSig);
        unsatGoals.add(query);
        logVerbose(1, "need inference to get from \"" + goal + "\" to \"" + goodSig + "\"", false);
    }
}

private void logVerbose(int level, String message, boolean decreaseDepth) {
    if (verbose >= level) {
        if (message != null) {
            Logger.msg(name, message);
        }
        if (decreaseDepth) {
            Logger.decDepth();
        } else {
            Logger.incDepth();
        }
    }
}