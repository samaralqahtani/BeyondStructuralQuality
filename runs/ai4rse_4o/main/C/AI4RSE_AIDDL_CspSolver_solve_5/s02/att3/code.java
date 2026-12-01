private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        logSolution(a);
        return a;
    }

    Term x = X.remove(0);
    logCurrentState(a, x);

    for (Term v : D.get(x)) {
        logValue(v);
        Substitution a_next = createNextSubstitution(a, x, v);

        if (areConstraintsSatisfied(x, a_next, C_map, C_scope)) {
            Substitution solution = solve(X, D, C_map, C_scope, a_next);
            if (solution != null) {
                decrementLogDepth();
                return solution;
            }
        }
    }

    X.add(0, x);
    decrementLogDepth();
    return null;
}

private void logSolution(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
}

private void logCurrentState(Substitution a, Term x) {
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
    if (verbose >= 1) {
        Logger.incDepth();
    }

    List<Function> constraints = C_map.getOrDefault(x, EmptyList);
    List<Term> scopes = C_scope.getOrDefault(x, EmptyTermList);

    for (int i = 0; i < constraints.size(); i++) {
        if (!isConstraintSatisfied(constraints.get(i), scopes.get(i), a_next)) {
            if (verbose >= 1) {
                Logger.decDepth();
            }
            return false;
        }
    }

    if (verbose >= 1) {
        Logger.decDepth();
    }
    return true;
}

private boolean isConstraintSatisfied(Function constraint, Term scope, Substitution a_next) {
    Term args = scope.substitute(a_next);
    Term result = constraint.apply(args);

    logConstraintResult(constraint, result);

    return result.getBooleanValue();
}

private void logConstraintResult(Function constraint, Term result) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + constraint);
        Logger.msg(this.loggerName, "Result: " + result);
    }
}

private void decrementLogDepth() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}