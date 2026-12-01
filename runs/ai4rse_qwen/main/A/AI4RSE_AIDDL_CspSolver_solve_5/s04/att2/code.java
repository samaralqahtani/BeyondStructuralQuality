private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, 
                          Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleEmptyX(a);
    }

    Term currentTerm = X.remove(0);
    logCurrentTermInfo(a, currentTerm);

    try {
        return processTermCandidates(X, D, C_map, C_scope, a, currentTerm);
    } finally {
        X.add(currentTerm);
        logDepthDecrease();
    }
}

private Substitution handleEmptyX(Substitution a) {
    logSolution(a);
    return a;
}

private void logCurrentTermInfo(Substitution a, Term currentTerm) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + currentTerm);
        Logger.incDepth();
    }
}

private Substitution processTermCandidates(List<Term> X, Map<Term, List<Term>> D, 
                                         Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope,
                                         Substitution a, Term currentTerm) {
    for (Term candidateValue : D.get(currentTerm)) {
        logCandidateValue(candidateValue);

        Substitution nextSubstitution = createNextSubstitution(a, currentTerm, candidateValue);
        logDepthIncrease();

        try {
            if (areConstraintsSatisfied(currentTerm, nextSubstitution, C_map, C_scope)) {
                Substitution solution = solve(X, D, C_map, C_scope, nextSubstitution);
                if (solution != null) {
                    return solution;
                }
            }
        } finally {
            logDepthDecrease();
        }
    }
    return null;
}

private void logSolution(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
}

private void logCandidateValue(Term candidateValue) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "v=" + candidateValue);
    }
}

private void logDepthIncrease() {
    if (verbose >= 1) {
        Logger.incDepth();
    }
}

private void logDepthDecrease() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}

private Substitution createNextSubstitution(Substitution a, Term term, Term value) {
    Substitution nextSubstitution = a.copy();
    nextSubstitution.add(term, value);
    return nextSubstitution;
}

private boolean areConstraintsSatisfied(Term term, Substitution substitution,
                                       Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope) {
    List<Function> constraints = C_map.getOrDefault(term, Collections.emptyList());
    List<Term> constraintScopes = C_scope.getOrDefault(term, Collections.emptyList());

    for (int i = 0; i < constraints.size(); i++) {
        if (!evaluateConstraint(constraints.get(i), constraintScopes.get(i), substitution)) {
            return false;
        }
    }
    return true;
}

private boolean evaluateConstraint(Function constraintFunction, Term scope, Substitution substitution) {
    Term scopedArgs = scope.substitute(substitution);
    Term result = constraintFunction.apply(scopedArgs);

    logConstraintEvaluation(constraintFunction, result);
    return result.getBooleanValue();
}

private void logConstraintEvaluation(Function constraintFunction, Term result) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
        Logger.msg(this.loggerName, "Result: " + result);
    }
}