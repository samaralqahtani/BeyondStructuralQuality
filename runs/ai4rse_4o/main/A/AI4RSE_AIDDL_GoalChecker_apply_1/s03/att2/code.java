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
        handleMatchingSignature(goal, goodSig, unsatGoals);
    }

    Logger.decDepth();
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        Term match = matchSignature(signature, goal);
        if (match != null) {
            return match;
        }
    }
    return null;
}

private Term matchSignature(Term signature, Term goal) {
    if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
        return checkTuple(signature, goal);
    } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
        return checkKeyValuePair(signature, goal);
    }
    return null;
}

private void handleMatchingSignature(Term goal, Term goodSig, Set<Term> unsatGoals) {
    if (!goal.equals(goodSig)) {
        unsatGoals.add(Term.tuple(goal, goodSig));
        logVerbose(1, "need inference to get from \"" + goal + "\" to \"" + goodSig + "\"");
    } else {
        logVerbose(1, "nothing to do");
    }
}

private void logVerbose(int level, String message) {
    if (verbose >= level) {
        if (message != null) {
            Logger.msg(name, message);
        }
    }
}