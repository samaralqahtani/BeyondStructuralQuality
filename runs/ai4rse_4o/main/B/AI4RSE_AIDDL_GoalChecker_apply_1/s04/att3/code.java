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
    logVerbose(() -> Logger.msg(name, "Checking domain for: " + goal), true);

    Term matchingSignature = findMatchingSignature(goal, signatures);

    if (matchingSignature != null) {
        evaluateGoalMatch(goal, matchingSignature, unsatisfiedGoals);
    }

    logVerbose(Logger::decDepth, false);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    return signatures.asCollection().stream()
            .map(signature -> matchSignature(goal, signature))
            .filter(result -> result != null)
            .findFirst()
            .orElse(null);
}

private Term matchSignature(Term goal, Term signature) {
    if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
        return checkTuple(signature, goal);
    } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
        return checkKeyValuePair(signature, goal);
    }
    return null;
}

private void evaluateGoalMatch(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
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