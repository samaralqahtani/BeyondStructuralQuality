private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        logSolution(a);
        return a;
    }

    Term x = X.remove(0);
    logState(a, x);

    for (Term v : D.get(x)) {
        logVariable(v);
        Substitution a_next = createNextSubstitution(a, x, v);

        if (areConstraintsSatisfied(x, a_next, C_map, C_scope)) {
            Substitution solution = solve(X, D, C_map, C_scope, a_next);
            if (solution != null) {
                logDepthDecrease();
                return solution;
            }
        }
    }

    X.add(0, x);
    logDepthDecrease();
    return null;
}

private void logSolution(Substitution a) {
    logVerbose(() -> Logger.msg(this.loggerName, "solution=" + a));
}

private void logState(Substitution a, Term x) {
    logVerbose(() -> {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + x);
        Logger.incDepth();
    });
}

private void logVariable(Term v) {
    logVerbose(() -> Logger.msg(this.loggerName, "v=" + v));
}

private Substitution createNextSubstitution(Substitution a, Term x, Term v) {
    Substitution a_next = a.copy();
    a_next.add(x, v);
    logVerbose(Logger::incDepth);
    return a_next;
}

private boolean areConstraintsSatisfied(Term x, Substitution a_next, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope) {
    List<Function> constraints = C_map.getOrDefault(x, EmptyList);
    List<Term> scopes = C_scope.getOrDefault(x, EmptyTermList);

    for (int i = 0; i < constraints.size(); i++) {
        if (!isConstraintValid(constraints.get(i), scopes.get(i), a_next)) {
            return false;
        }
    }

    logVerbose(Logger::decDepth);
    return true;
}

private boolean isConstraintValid(Function constraint, Term scope, Substitution a_next) {
    Term args = scope.substitute(a_next);
    Term result = constraint.apply(args);

    logVerbose(() -> {
        Logger.msg(this.loggerName, "Constraint: " + constraint);
        Logger.msg(this.loggerName, "Result: " + result);
    });

    return result.getBooleanValue();
}

private void logDepthDecrease() {
    logVerbose(Logger::decDepth);
}

private void logVerbose(Runnable logAction) {
    if (verbose >= 1) {
        logAction.run();
    }
}