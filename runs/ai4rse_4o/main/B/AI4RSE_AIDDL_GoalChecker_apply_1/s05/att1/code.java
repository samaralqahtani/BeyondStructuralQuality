public Term apply(Term args) {
    SetTerm goals = args.get(PlanningTerm.Goal).asSet();
    SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();

    Set<Term> unsatisfiedGoals = new HashSet<>();

    for (Term goal : goals) {
        logVerbose(() -> Logger.msg(name, "Checking domain for: " + goal));
        Logger.incDepth();

        Term matchingSignature = findMatchingSignature(goal, signatures);

        if (matchingSignature != null) {
            processMatchingSignature(goal, matchingSignature, unsatisfiedGoals);
        }

        Logger.decDepth();
    }

    return Term.set(unsatisfiedGoals);
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        Term result = null;

        if (signature instanceof TupleTerm && goal instanceof TupleTerm) {
            result = this.checkTuple(signature, goal);
        } else if (signature instanceof KeyValueTerm && goal instanceof KeyValueTerm) {
            result = this.checkKeyValuePair(signature, goal);
        }

        if (result != null) {
            return result;
        }
    }
    return null;
}

private void processMatchingSignature(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
    if (!goal.equals(matchingSignature)) {
        Term query = Term.tuple(goal, matchingSignature);
        unsatisfiedGoals.add(query);
        logVerbose(() -> Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\""));
    } else {
        logVerbose(() -> Logger.msg(name, "nothing to do"));
    }
}

private void logVerbose(Runnable logAction) {
    if (verbose >= 1) {
        logAction.run();
    }
}