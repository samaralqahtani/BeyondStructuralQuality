private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        logSolution(a);
        return a;
    }

    Term x = X.remove(0);
    logState(a, x);

    Substitution solution = processDomainValues(X, D, C_map, C_scope, a, x);
    if (solution != null) {
        return solution;
    }

    X.add(0, x);
    logDepthDecrease();
    return null;
}

private Substitution processDomainValues(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a, Term x) {
    for (Term v : D.getOrDefault(x, Collections.emptyList())) {
        logValue(v);
        Substitution a_next = createNextSubstitution(a, x, v);

        if (constraintsSatisfied(x, a_next, C_map, C_scope)) {
            Substitution solution = solve(X, D, C_map, C_scope, a_next);
            if (solution != null) {
                logDepthDecrease();
                return solution;
            }
        }
    }
    return null;
}

private boolean constraintsSatisfied(Term x, Substitution a_next, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope) {
    logDepthIncrease();

    List<Function> constraints = C_map.getOrDefault(x, Collections.emptyList());
    List<Term> scopes = C_scope.getOrDefault(x, Collections.emptyList());

    boolean allSatisfied = IntStream.range(0, constraints.size())
            .allMatch(i -> isConstraintSatisfied(constraints.get(i), scopes.get(i), a_next));

    logDepthDecrease();
    return allSatisfied;
}

private boolean isConstraintSatisfied(Function c_fun, Term scope, Substitution a_next) {
    Term args = scope.substitute(a_next);
    Term result = c_fun.apply(args);

    logConstraint(c_fun, result);

    return result.getBooleanValue();
}

private Substitution createNextSubstitution(Substitution a, Term x, Term v) {
    Substitution a_next = a.copy();
    a_next.add(x, v);
    return a_next;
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

private void logConstraint(Function c_fun, Term result) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + c_fun);
        Logger.msg(this.loggerName, "Result: " + result);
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