private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleEmptyVariableList(a);
    }

    Term currentVariable = X.remove(0);
    logCurrentState(a, currentVariable);

    try {
        return findSolutionForVariable(currentVariable, X, D, C_map, C_scope, a);
    } finally {
        X.add(0, currentVariable);
        decreaseLogDepthIfNeeded();
    }
}

private Substitution handleEmptyVariableList(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "solution=" + a);
    }
    return a;
}

private void logCurrentState(Substitution a, Term currentVariable) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "a=" + a);
        Logger.msg(loggerName, "x=" + currentVariable);
        Logger.incDepth();
    }
}

private Substitution findSolutionForVariable(Term variable, List<Term> remainingVariables, 
                                           Map<Term, List<Term>> domains, 
                                           Map<Term, List<Function>> constraintMap, 
                                           Map<Term, List<Term>> constraintScope, 
                                           Substitution currentAssignment) {
    for (Term value : domains.get(variable)) {
        if (verbose >= 1) {
            Logger.msg(loggerName, "v=" + value);
        }

        Substitution extendedAssignment = currentAssignment.copy().add(variable, value);
        
        if (areConstraintsSatisfied(variable, constraintMap, constraintScope, extendedAssignment)) {
            Substitution solution = solve(remainingVariables, domains, constraintMap, constraintScope, extendedAssignment);
            if (solution != null) {
                return solution;
            }
        }
    }
    return null;
}

private boolean areConstraintsSatisfied(Term variable, Map<Term, List<Function>> constraintMap,
                                      Map<Term, List<Term>> constraintScope, Substitution assignment) {
    List<Function> constraints = constraintMap.getOrDefault(variable, EmptyList);
    List<Term> scopes = constraintScope.getOrDefault(variable, EmptyTermList);
    
    if (verbose >= 1) {
        Logger.incDepth();
    }

    try {
        for (int i = 0; i < constraints.size(); i++) {
            if (!evaluateConstraint(constraints.get(i), scopes.get(i), assignment)) {
                return false;
            }
        }
        return true;
    } finally {
        if (verbose >= 1) {
            Logger.decDepth();
        }
    }
}

private boolean evaluateConstraint(Function constraintFunction, Term scope, Substitution assignment) {
    Term arguments = scope.substitute(assignment);
    Term result = constraintFunction.apply(arguments);

    if (verbose >= 1) {
        Logger.msg(loggerName, "Constraint: " + constraintFunction);
        Logger.msg(loggerName, "Result: " + result);
    }

    return result.getBooleanValue();
}

private void decreaseLogDepthIfNeeded() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}