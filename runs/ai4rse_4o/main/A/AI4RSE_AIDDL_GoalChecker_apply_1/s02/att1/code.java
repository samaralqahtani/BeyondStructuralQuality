public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
    Set<Term> unsatGoals = new HashSet<>();

    for (Term goal : goals) {
        logVerbose(1, "Checking domain for: " + goal);
        Term goodSig = findMatchingSignature(goal, signatures);

        if (goodSig != null) {
            processGoal(goal, goodSig, unsatGoals);
        } else {
            logVerbose(1, "nothing to do");
        }
        logVerbose(1, null, true); // Decrease depth
    }

    return Term.set(unsatGoals);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        Term match = checkSignatureMatch(signature, goal);
        if (match != null) {
            return match;
        }
    }
    return null;
}

private Term checkSignatureMatch(Term signature, Term goal) {
    if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
        return checkTuple(signature, goal);
    } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
        return checkKeyValuePair(signature, goal);
    }
    return null;
}

private void processGoal(Term goal, Term goodSig, Set<Term> unsatGoals) {
    if (!goal.equals(goodSig)) {
        Term query = Term.tuple(goal, goodSig);
        unsatGoals.add(query);
        logVerbose(1, "need inference to get from \"" + goal + "\" to \"" + goodSig + "\"");
    }
}

private void logVerbose(int level, String message) {
    logVerbose(level, message, false);
}

private void logVerbose(int level, String message, boolean decreaseDepth) {
    if (verbose >= level) {
        if (message != null) {
            Logger.msg(name, message);
        }
        if (decreaseDepth) {
            Logger.decDepth();
        } else {
            Logger.incDepth();
        }
    }
}