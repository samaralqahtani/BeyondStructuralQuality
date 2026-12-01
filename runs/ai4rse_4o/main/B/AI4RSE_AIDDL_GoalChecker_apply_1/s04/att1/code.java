public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();

    Set<Term> unsatisfiedGoals = new HashSet<>();

    for (Term goal : goals) {
        logVerbose(() -> Logger.msg(name, "Checking domain for: " + goal), true);

        Term matchingSignature = findMatchingSignature(goal, signatures);

        if (matchingSignature != null) {
            processMatchingSignature(goal, matchingSignature, unsatisfiedGoals);
        }

        logVerbose(Logger::decDepth, false);
    }

    return Term.set(unsatisfiedGoals);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        Term result = checkSignatureMatch(goal, signature);
        if (result != null) {
            return result;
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

private void processMatchingSignature(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
    if (!goal.equals(matchingSignature)) {
        Term query = Term.tuple(goal, matchingSignature);
        unsatisfiedGoals.add(query);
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