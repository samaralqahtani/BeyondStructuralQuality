public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();

    Set<Term> unsatisfiedGoals = new HashSet<>();

    for (Term goal : goals) {
        logVerbose(() -> Logger.msg(name, "Checking domain for: " + goal), true);

        Term matchingSignature = findMatchingSignature(goal, signatures);

        handleGoalProcessing(goal, matchingSignature, unsatisfiedGoals);

        logVerbose(Logger::decDepth, false);
    }

    return Term.set(unsatisfiedGoals);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    return signatures.asCollection().stream()
            .map(signature -> checkSignatureMatch(goal, signature))
            .filter(result -> result != null)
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

private void handleGoalProcessing(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
    if (matchingSignature == null) {
        return;
    }

    if (!goal.equals(matchingSignature)) {
        unsatisfiedGoals.add(Term.tuple(goal, matchingSignature));
        logVerbose(() -> Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\""), true);
    } else {
        logVerbose(() -> Logger.msg(name, "nothing to do"), true);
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