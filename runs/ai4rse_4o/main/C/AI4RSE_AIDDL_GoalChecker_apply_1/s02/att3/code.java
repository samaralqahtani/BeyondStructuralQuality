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
    logVerboseStart("Checking domain for: " + goal);

    Term matchingSignature = findMatchingSignature(goal, signatures);
    if (matchingSignature != null) {
        handleMatchingSignature(goal, matchingSignature, unsatisfiedGoals);
    }

    logVerboseEnd();
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    return signatures.asCollection().stream()
            .map(signature -> matchSignature(signature, goal))
            .filter(result -> result != null)
            .findFirst()
            .orElse(null);
}

private Term matchSignature(Term signature, Term goal) {
    if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
        return checkTuple(signature, goal);
    } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
        return checkKeyValuePair(signature, goal);
    }
    return null;
}

private void handleMatchingSignature(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
    if (!goal.equals(matchingSignature)) {
        unsatisfiedGoals.add(Term.tuple(goal, matchingSignature));
        logVerbose("need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\"");
    } else {
        logVerbose("nothing to do");
    }
}

private void logVerboseStart(String message) {
    if (verbose >= 1) {
        Logger.msg(name, message);
        Logger.incDepth();
    }
}

private void logVerboseEnd() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}

private void logVerbose(String message) {
    if (verbose >= 1) {
        Logger.msg(name, message);
    }
}