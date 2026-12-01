public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
    Set<Term> unsatisfiedGoals = new HashSet<>();

    for (Term goal : goals) {
        logVerbose("Checking domain for: " + goal, true);

        Term matchingSignature = findMatchingSignature(goal, signatures);
        processGoal(goal, matchingSignature, unsatisfiedGoals);

        logVerbose(null, false);
    }

    return Term.set(unsatisfiedGoals);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
            Term result = checkTuple(signature, goal);
            if (result != null) {
                return result;
            }
        } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
            Term result = checkKeyValuePair(signature, goal);
            if (result != null) {
                return result;
            }
        }
    }
    return null;
}

private void processGoal(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
    if (matchingSignature != null) {
        if (!goal.equals(matchingSignature)) {
            unsatisfiedGoals.add(Term.tuple(goal, matchingSignature));
            logVerbose("need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\"", false);
        } else {
            logVerbose("nothing to do", false);
        }
    }
}

private void logVerbose(String message, boolean increaseDepth) {
    if (verbose >= 1) {
        if (message != null) {
            Logger.msg(name, message);
        }
        if (increaseDepth) {
            Logger.incDepth();
        } else {
            Logger.decDepth();
        }
    }
}