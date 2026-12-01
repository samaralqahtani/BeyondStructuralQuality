public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
    Set<Term> unsatGoals = new HashSet<>();

    for (Term goal : goals) {
        logVerbose(() -> Logger.msg(name, "Checking domain for: " + goal), true);

        Term goodSig = findMatchingSignature(goal, signatures);

        handleGoalResult(goal, goodSig, unsatGoals);

        logVerbose(Logger::decDepth, false);
    }

    return Term.set(unsatGoals);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    return signatures.asCollection().stream()
            .map(signature -> checkSignatureMatch(goal, signature))
            .filter(match -> match != null)
            .findFirst()
            .orElse(null);
}

private Term checkSignatureMatch(Term goal, Term signature) {
    if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
        return checkTuple(signature, goal);
    } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
        return checkKeyValuePair(signature, goal);
    }
    return null;
}

private void handleGoalResult(Term goal, Term goodSig, Set<Term> unsatGoals) {
    if (goodSig == null) return;

    if (!goal.equals(goodSig)) {
        unsatGoals.add(Term.tuple(goal, goodSig));
        logVerbose(() -> Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + goodSig + "\""), false);
    } else {
        logVerbose(() -> Logger.msg(name, "nothing to do"), false);
    }
}

private void logVerbose(Runnable logAction, boolean increaseDepth) {
    if (verbose >= 1) {
        logAction.run();
        if (increaseDepth) {
            Logger.incDepth();
        }
    }
}