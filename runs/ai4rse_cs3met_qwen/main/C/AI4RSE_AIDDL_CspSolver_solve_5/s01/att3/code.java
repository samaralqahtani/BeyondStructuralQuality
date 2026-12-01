private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleBaseCase(a);
    }
    
    Term currentVar = X.remove(0);
    logVariableSelection(a, currentVar);
    
    try {
        return findSolutionForVariable(X, D, C_map, C_scope, a, currentVar);
    } finally {
        X.add(0, currentVar);
        decreaseLoggingDepth();
    }
}

private Substitution handleBaseCase(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "solution=" + a);
    }
    return a;
}

private void logVariableSelection(Substitution a, Term currentVar) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "a=" + a);
        Logger.msg(loggerName, "x=" + currentVar);
        Logger.incDepth();
    }
}

private Substitution findSolutionForVariable(List<Term> X, Map<Term, List<Term>> D, 
                                           Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, 
                                           Substitution a, Term currentVar) {
    for (Term value : D.get(currentVar)) {
        Substitution extendedAssignment = extendAssignment(a, currentVar, value);
        
        if (areConstraintsSatisfied(currentVar, C_map, C_scope, extendedAssignment)) {
            Substitution result = solve(X, D, C_map, C_scope, extendedAssignment);
            if (result != null) {
                return result;
            }
        }
    }
    return null;
}

private Substitution extendAssignment(Substitution a, Term var, Term value) {
    Substitution extended = a.copy();
    extended.add(var, value);
    
    if (verbose >= 1) {
        Logger.msg(loggerName, "v=" + value);
        Logger.incDepth();
    }
    
    return extended;
}

private boolean areConstraintsSatisfied(Term var, Map<Term, List<Function>> C_map, 
                                     Map<Term, List<Term>> C_scope, Substitution assignment) {
    List<Function> constraints = C_map.getOrDefault(var, EmptyList);
    List<Term> scopes = C_scope.getOrDefault(var, EmptyTermList);
    
    try {
        return evaluateAllConstraints(constraints, scopes, assignment);
    } finally {
        decreaseLoggingDepth();
    }
}

private boolean evaluateAllConstraints(List<Function> constraints, List<Term> scopes, Substitution assignment) {
    for (int i = 0; i < constraints.size(); i++) {
        Function constraint = constraints.get(i);
        Term args = scopes.get(i).substitute(assignment);
        Term result = constraint.apply(args);
        
        logConstraintEvaluation(constraint, result);
        
        if (!result.getBooleanValue()) {
            return false;
        }
    }
    return true;
}

private void logConstraintEvaluation(Function constraint, Term result) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "Constraint: " + constraint);
        Logger.msg(loggerName, "Result: " + result);
    }
}

private void decreaseLoggingDepth() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}