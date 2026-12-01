private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map,
                           Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        logSolutionIfVerbose(a);
        return a;
    }

    Term x = extractNextVariable(X);
    logVariableAssignmentIfVerbose(a, x);

    try {
        return solveForVariable(x, X, D, C_map, C_scope, a);
    } finally {
        X.add(0, x);
        decrementLogDepthIfVerbose();
    }
}

private void logSolutionIfVerbose(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "solution=" + a);
    }
}

private Term extractNextVariable(List<Term> X) {
    Term x = X.get(0);
    X.remove(0);
    return x;
}

private void logVariableAssignmentIfVerbose(Substitution a, Term x) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "a=" + a);
        Logger.msg(loggerName, "x=" + x);
        Logger.incDepth();
    }
}

private Substitution solveForVariable(Term x, List<Term> X, Map<Term, List<Term>> D,
                                    Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope,
                                    Substitution a) {
    for (Term v : D.get(x)) {
        logCurrentValueIfVerbose(v);
        Substitution aNext = createExtendedSubstitution(a, x, v);
        
        if (areConstraintsSatisfied(x, C_map, C_scope, aNext)) {
            Substitution solution = solve(X, D, C_map, C_scope, aNext);
            if (solution != null) {
                return solution;
            }
        }
    }
    return null;
}

private void logCurrentValueIfVerbose(Term v) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "v=" + v);
    }
}

private Substitution createExtendedSubstitution(Substitution a, Term x, Term v) {
    Substitution aNext = a.copy();
    aNext.add(x, v);
    return aNext;
}

private boolean areConstraintsSatisfied(Term x, Map<Term, List<Function>> C_map,
                                      Map<Term, List<Term>> C_scope, Substitution aNext) {
    incrementLogDepthIfVerbose();
    
    try {
        List<Function> constraints = C_map.getOrDefault(x, EmptyList);
        List<Term> constraintScopes = C_scope.getOrDefault(x, EmptyTermList);
        return checkAllConstraints(constraints, constraintScopes, aNext);
    } finally {
        decrementLogDepthIfVerbose();
    }
}

private void incrementLogDepthIfVerbose() {
    if (verbose >= 1) Logger.incDepth();
}

private void decrementLogDepthIfVerbose() {
    if (verbose >= 1) Logger.decDepth();
}

private boolean checkAllConstraints(List<Function> constraints, List<Term> constraintScopes,
                                  Substitution aNext) {
    for (int i = 0; i < constraints.size(); i++) {
        Function constraintFunction = constraints.get(i);
        Term arguments = constraintScopes.get(i).substitute(aNext);
        Term result = constraintFunction.apply(arguments);
        
        if (!logAndCheckConstraintResult(constraintFunction, result)) {
            return false;
        }
    }
    return true;
}

private boolean logAndCheckConstraintResult(Function constraintFunction, Term result) {
    logConstraintEvaluationIfVerbose(constraintFunction, result);
    return result.getBooleanValue();
}

private void logConstraintEvaluationIfVerbose(Function constraintFunction, Term result) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "Constraint: " + constraintFunction);
        Logger.msg(loggerName, "Result: " + result);
    }
}