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
    if (verbose >= 1) {
        Logger.msg(name, "Checking domain for: " + goal);
        Logger.incDepth();
    }

    Term matchingSignature = findMatchingSignature(goal, signatures);
    
    if (matchingSignature != null) {
        handleMatchingSignature(goal, matchingSignature, unsatisfiedGoals);
    }

    if (verbose >= 1) {
        Logger.decDepth();
    }
}

private Term findMatchingSignature(Term goal, SetTerm signatures) {
    for (Term signature : signatures.asCollection()) {
        if (isCompatibleTuplePair(signature, goal)) {
            Term result = this.checkTuple(signature, goal);
            if (result != null) {
                return result;
            }
        } else if (isCompatibleKeyValuePair(signature, goal)) {
            Term result = this.checkKeyValuePair(signature, goal);
            if (result != null) {
                return result;
            }
        }
    }
    return null;
}

private boolean isCompatibleTuplePair(Term signature, Term goal) {
    return signature instanceof TupleTerm && goal instanceof TupleTerm;
}

private boolean isCompatibleKeyValuePair(Term signature, Term goal) {
    return signature instanceof KeyValueTerm && goal instanceof KeyValueTerm;
}

private void handleMatchingSignature(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
    if (!goal.equals(matchingSignature)) {
        Term query = Term.tuple(goal, matchingSignature);
        unsatisfiedGoals.add(query);
        if (verbose >= 1) {
            Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\"");
        }
    } else {
        if (verbose >= 1) {
            Logger.msg(name, "nothing to do");
        }
    }
}