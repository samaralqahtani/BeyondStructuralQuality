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
    logVerbose("Checking domain for: " + goal, true);

    Term matchingSignature = findMatchingSignature(goal, signatures);

    if (matchingSignature != null) {
        addUnsatisfiedGoalIfNeeded(goal, matchingSignature, unsatisfiedGoals);
    }

    logVerbose(null, false);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        Term result = matchSignature(goal, signature);
        if (result != null) {
            return result;
        }
    }
    return null;
}

private Term matchSignature(Term goal, Term signature) {
    if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
        return checkTuple(signature, goal);
    } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
        return checkKeyValuePair(signature, goal);
    }
    return null;
}

private void addUnsatisfiedGoalIfNeeded(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
    if (!goal.equals(matchingSignature)) {
        unsatisfiedGoals.add(Term.tuple(goal, matchingSignature));
        logVerbose("need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\"", false);
    } else {
        logVerbose("nothing to do", false);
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