public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();

    Set<Term> unsatGoals = new HashSet<>();

    for (Term goal : goals) {
        logVerbose(() -> Logger.msg(name, "Checking domain for: " + goal));
        Logger.incDepth();

        Term goodSig = findMatchingSignature(goal, signatures);

        if (goodSig != null) {
            processGoal(goal, goodSig, unsatGoals);
        }

        Logger.decDepth();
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