private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map,
        Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleSolutionFound(a);
    }

    Term x = X.remove(0);
    logVariableProcessing(x, a);

    for (Term v : D.get(x)) {
        Substitution result = processValueForVariable(X, D, C_map, C_scope, a, x, v);
        if (result != null) {
            Logger.decDepthIfVerbose(verbose);
            return result;
        }
    }

    X.add(0, x);
    Logger.decDepthIfVerbose(verbose);
    return null;
}

private Substitution handleSolutionFound(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "solution=" + a);
    }
    return a;
}

private void logVariableProcessing(Term x, Substitution a) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "a=" + a);
        Logger.msg(loggerName, "x=" + x);
        Logger.incDepth();
    }
}

private Substitution processValueForVariable(List<Term> X, Map<Term, List<Term>> D,
        Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a, Term x, Term v) {
    if (verbose >= 1)
        Logger.msg(loggerName, "v=" + v);

    Substitution a_next = a.copy();
    a_next.add(x, v);

    if (verbose >= 1)
        Logger.incDepth();

    if (checkConstraintsForVariable(x, C_map, C_scope, a_next)) {
        Substitution solution = solve(X, D, C_map, C_scope, a_next);
        if (solution != null) {
            return solution;
        }
    }

    Logger.decDepthIfVerbose(verbose);
    return null;
}

private boolean checkConstraintsForVariable(Term x, Map<Term, List<Function>> C_map,
        Map<Term, List<Term>> C_scope, Substitution a_next) {
    List<Function> C_x = C_map.getOrDefault(x, EmptyList);
    List<Term> C_scopes_x = C_scope.getOrDefault(x, EmptyTermList);

    for (int i = 0; i < C_x.size(); i++) {
        if (!evaluateConstraint(C_x.get(i), C_scopes_x.get(i), a_next)) {
            Logger.decDepthIfVerbose(verbose);
            return false;
        }
    }

    Logger.decDepthIfVerbose(verbose);
    return true;
}

private boolean evaluateConstraint(Function c_fun, Term scope, Substitution assignment) {
    Term args = scope.substitute(assignment);
    Term result = c_fun.apply(args);

    if (verbose >= 1) {
        Logger.msg(loggerName, "Constraint: " + c_fun);
        Logger.msg(loggerName, "Result: " + result);
    }

    return result.getBooleanValue();
}