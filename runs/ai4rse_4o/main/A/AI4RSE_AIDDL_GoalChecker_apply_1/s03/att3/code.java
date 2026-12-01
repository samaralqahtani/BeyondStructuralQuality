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
    logVerbose(1, "Checking domain for: " + goal);
    Logger.incDepth();

    Term goodSig = findMatchingSignature(goal, signatures);

    if (goodSig != null) {
        addUnsatisfiedGoalIfNeeded(goal, goodSig, unsatGoals);
    } else {
        logVerbose(1, "No matching signature found for goal: " + goal);
    }

    Logger.decDepth();
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    return signatures.asCollection().stream()
            .map(signature -> matchSignature(signature, goal))
            .filter(Objects::nonNull)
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

private void addUnsatisfiedGoalIfNeeded(Term goal, Term goodSig, Set<Term> unsatGoals) {
    if (!goal.equals(goodSig)) {
        unsatGoals.add(Term.tuple(goal, goodSig));
        logVerbose(1, "Need inference to get from \"" + goal + "\" to \"" + goodSig + "\"");
    } else {
        logVerbose(1, "Nothing to do for goal: " + goal);
    }
}

private void logVerbose(int level, String message) {
    if (verbose >= level) {
        Logger.msg(name, message);
    }
}