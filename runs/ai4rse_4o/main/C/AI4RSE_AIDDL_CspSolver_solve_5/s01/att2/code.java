private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        logSolution(a);
        return a;
    }

    Term x = X.remove(0);
    logVariableState(a, x);

    for (Term v : D.get(x)) {
        logValue(v);
        Substitution a_next = createNextSubstitution(a, x, v);

        if (areAllConstraintsSatisfied(x, a_next, C_map, C_scope)) {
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
    logMessage("solution=" + a);
}

private void logVariableState(Substitution a, Term x) {
    logMessage("a=" + a);
    logMessage("x=" + x);
    increaseLogDepth();
}

private void logValue(Term v) {
    logMessage("v=" + v);
}

private Substitution createNextSubstitution(Substitution a, Term x, Term v) {
    Substitution a_next = a.copy();
    a_next.add(x, v);
    return a_next;
}

private boolean areAllConstraintsSatisfied(Term x, Substitution a_next, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope) {
    increaseLogDepth();

    List<Function> constraints = C_map.getOrDefault(x, EmptyList);
    List<Term> scopes = C_scope.getOrDefault(x, EmptyTermList);

    for (int i = 0; i < constraints.size(); i++) {
        if (!isConstraintSatisfied(constraints.get(i), scopes.get(i), a_next)) {
            decreaseLogDepth();
            return false;
        }
    }

    decreaseLogDepth();
    return true;
}

private boolean isConstraintSatisfied(Function constraint, Term scope, Substitution a_next) {
    Term args = scope.substitute(a_next);
    Term result = constraint.apply(args);

    logConstraintResult(constraint, result);

    return result.getBooleanValue();
}

private void logConstraintResult(Function constraint, Term result) {
    logMessage("Constraint: " + constraint);
    logMessage("Result: " + result);
}

private void logMessage(String message) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, message);
    }
}

private void increaseLogDepth() {
    if (verbose >= 1) {
        Logger.incDepth();
    }
}

private void decreaseLogDepth() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}