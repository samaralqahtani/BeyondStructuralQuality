public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();

    Set<Term> unsatGoals = new HashSet<>();

    for (Term goal : goals) {
        logVerbose("Checking domain for: " + goal, true);

        Term goodSig = findMatchingSignature(goal, signatures);

        if (goodSig != null) {
            processGoal(goal, goodSig, unsatGoals);
        }

        logVerbose(null, false);
    }

    return Term.set(unsatGoals);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        Term match = null;

        if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
            match = checkTuple(signature, goal);
        } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
            match = checkKeyValuePair(signature, goal);
        }

        if (match != null) {
            return match;
        }
    }
    return null;
}

private void processGoal(Term goal, Term goodSig, Set<Term> unsatGoals) {
    if (!goal.equals(goodSig)) {
        Term query = Term.tuple(goal, goodSig);
        unsatGoals.add(query);
        logVerbose("need inference to get from \"" + goal + "\" to \"" + goodSig + "\"", false);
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