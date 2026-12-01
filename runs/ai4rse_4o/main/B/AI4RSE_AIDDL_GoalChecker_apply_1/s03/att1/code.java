public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
    Set<Term> unsatisfiedGoals = new HashSet<>();

    for (Term goal : goals) {
        logVerbose(() -> Logger.msg(name, "Checking domain for: " + goal), true);

        Term matchingSignature = findMatchingSignature(goal, signatures);
        processGoal(goal, matchingSignature, unsatisfiedGoals);

        logVerbose(Logger::decDepth, false);
    }

    return Term.set(unsatisfiedGoals);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
            Term result = checkTuple(signature, goal);
            if (result != null) return result;
        } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
            Term result = checkKeyValuePair(signature, goal);
            if (result != null) return result;
        }
    }
    return null;
}

private void processGoal(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
    if (matchingSignature != null) {
        if (!goal.equals(matchingSignature)) {
            unsatisfiedGoals.add(Term.tuple(goal, matchingSignature));
            logVerbose(() -> Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\""), true);
        } else {
            logVerbose(() -> Logger.msg(name, "nothing to do"), true);
        }
    }
}

private void logVerbose(Runnable logAction, boolean incrementDepth) {
    if (verbose >= 1) {
        logAction.run();
        if (incrementDepth) Logger.incDepth();
    }
}