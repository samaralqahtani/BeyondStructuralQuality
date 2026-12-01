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
    for (Term v : D.get(x)) {
        logValue(v);
        Substitution a_next = createNextSubstitution(a, x, v);

        if (areConstraintsSatisfied(C_map, C_scope, x, a_next)) {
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
    if (verbose >= 1) {
        Logger.incDepth();
    }
    return a_next;
}

private boolean areConstraintsSatisfied(Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Term x, Substitution a_next) {
    List<Function> C_x = C_map.getOrDefault(x, EmptyList);
    List<Term> C_scopes_x = C_scope.getOrDefault(x, EmptyTermList);

    for (int i = 0; i < C_x.size(); i++) {
        if (!isConstraintSatisfied(C_x.get(i), C_scopes_x.get(i), a_next)) {
            return false;
        }
    }
    if (verbose >= 1) {
        Logger.decDepth();
    }
    return true;
}

private boolean isConstraintSatisfied(Function c_fun, Term scope, Substitution a_next) {
    Term args = scope.substitute(a_next);
    Term result = c_fun.apply(args);

    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + c_fun);
        Logger.msg(this.loggerName, "Result: " + result);
    }

    return result.getBooleanValue();
}

private void logDepthDecrease() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}