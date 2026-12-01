public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();

    Set<Term> unsatGoals = new HashSet<>();

    for (Term goal : goals) {
        logVerbose(() -> Logger.msg(name, "Checking domain for: " + goal));
        Logger.incDepth();

        Term goodSig = findMatchingSignature(goal, signatures);

        handleGoalProcessing(goal, goodSig, unsatGoals);

        Logger.decDepth();
    }

    return Term.set(unsatGoals);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    return signatures.asCollection().stream()
            .map(signature -> checkSignatureMatch(signature, goal))
            .filter(match -> match != null)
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

private void handleGoalProcessing(Term goal, Term goodSig, Set<Term> unsatGoals) {
    if (goodSig == null) {
        return;
    }

    if (!goal.equals(goodSig)) {
        unsatGoals.add(Term.tuple(goal, goodSig));
        logVerbose(() -> Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + goodSig + "\""));
    } else {
        logVerbose(() -> Logger.msg(name, "nothing to do"));
    }
}

private void logVerbose(Runnable logAction) {
    if (verbose >= 1) {
        logAction.run();
    }
}