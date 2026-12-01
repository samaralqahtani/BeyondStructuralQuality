public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
    Set<Term> unsatGoals = new HashSet<>();

    for (Term goal : goals) {
        logVerbose(() -> Logger.msg(name, "Checking domain for: " + goal), true);

        Term goodSig = findMatchingSignature(goal, signatures);

        if (goodSig != null) {
            processMatchingSignature(goal, goodSig, unsatGoals);
        }

        logVerbose(Logger::decDepth, false);
    }

    return Term.set(unsatGoals);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        Term match = checkSignatureMatch(goal, signature);
        if (match != null) {
            return match;
        }
    }
    return null;
}

private Term checkSignatureMatch(Term goal, Term signature) {
    if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
        return checkTuple(signature, goal);
    } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
        return checkKeyValuePair(signature, goal);
    }
    return null;
}

private void processMatchingSignature(Term goal, Term goodSig, Set<Term> unsatGoals) {
    if (!goal.equals(goodSig)) {
        Term query = Term.tuple(goal, goodSig);
        unsatGoals.add(query);
        logVerbose(() -> Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + goodSig + "\""), false);
    } else {
        logVerbose(() -> Logger.msg(name, "nothing to do"), false);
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