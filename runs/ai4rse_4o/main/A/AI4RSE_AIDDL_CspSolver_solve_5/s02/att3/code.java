private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        logSolution(a);
        return a;
    }

    Term x = X.remove(0);
    logState(a, x);

    Substitution solution = processDomainValues(X, D, C_map, C_scope, a, x);

    X.add(0, x);
    logDepthDecrease();
    return solution;
}

private Substitution processDomainValues(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a, Term x) {
    for (Term v : D.get(x)) {
        logValue(v);
        Substitution a_next = createNextSubstitution(a, x, v);

        if (areConstraintsSatisfied(x, a_next, C_map, C_scope)) {
            Substitution solution = solve(X, D, C_map, C_scope, a_next);
            if (solution != null) {
                logDepthDecrease();
                return solution;
            }
        }
    }
    return null;
}

private void logSolution(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
}

private void logState(Substitution a, Term x) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + x);
        Logger.incDepth();
    }
}

private void logValue(Term v) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "v=" + v);
    }
}

private Substitution createNextSubstitution(Substitution a, Term x, Term v) {
    Substitution a_next = a.copy();
    a_next.add(x, v);
    return a_next;
}

private boolean areConstraintsSatisfied(Term x, Substitution a_next, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope) {
    if (verbose >= 1) Logger.incDepth();

    List<Function> constraints = C_map.getOrDefault(x, EmptyList);
    List<Term> scopes = C_scope.getOrDefault(x, EmptyTermList);

    boolean allSatisfied = validateConstraints(constraints, scopes, a_next);

    logDepthDecrease();
    return allSatisfied;
}

private boolean validateConstraints(List<Function> constraints, List<Term> scopes, Substitution a_next) {
    for (int i = 0; i < constraints.size(); i++) {
        if (!isConstraintValid(constraints.get(i), scopes.get(i), a_next)) {
            return false;
        }
    }
    return true;
}

private boolean isConstraintValid(Function constraint, Term scope, Substitution a_next) {
    Term substitutedArgs = scope.substitute(a_next);
    Term result = constraint.apply(substitutedArgs);

    logConstraintEvaluation(constraint, result);

    return result.getBooleanValue();
}

private void logConstraintEvaluation(Function constraint, Term result) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + constraint);
        Logger.msg(this.loggerName, "Result: " + result);
    }
}

private void logDepthDecrease() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}