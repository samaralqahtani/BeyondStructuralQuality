private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
    if ( X.isEmpty() ) {
        return handleEmptyX(a);
    }
    
    Term x = X.remove(0);
    logTermInfo(a, x);
    
    try {
        return processVariables(X, D, C_map, C_scope, a, x);
    } finally {
        X.add(0, x);
        if (verbose >= 1) Logger.decDepth();
    }
}

private Substitution handleEmptyX(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
    return a;
}

private void logTermInfo(Substitution a, Term x) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + x);
        Logger.incDepth();
    }
}

private Substitution processVariables(List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, 
        Map<Term,List<Term>> C_scope, Substitution a, Term x) {
    for ( Term v : D.get(x) ) {
        Substitution result = processSingleVariable(X, D, C_map, C_scope, a, x, v);
        if (result != null) {
            return result;
        }
    }
    return null;
}

private Substitution processSingleVariable(List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, 
        Map<Term,List<Term>> C_scope, Substitution a, Term x, Term v) {
    if (verbose >= 1) Logger.msg(this.loggerName, "v=" + v);
    
    Substitution aNext = a.copy();
    aNext.add(x, v);
    
    if (verbose >= 1) Logger.incDepth();
    
    try {
        if (areAllConstraintsSatisfied(x, aNext, C_map, C_scope)) {
            return solveRecursively(X, D, C_map, C_scope, aNext);
        }
        return null;
    } finally {
        if (verbose >= 1) Logger.decDepth();
    }
}

private boolean areAllConstraintsSatisfied(Term x, Substitution aNext, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope) {
    List<Function> constraints = C_map.getOrDefault(x, EmptyList);
    List<Term> scopes = C_scope.getOrDefault(x, EmptyTermList);
    
    for (int i = 0; i < constraints.size(); i++) {
        if (!isConstraintSatisfied(constraints.get(i), scopes.get(i), aNext)) {
            return false;
        }
    }
    return true;
}

private boolean isConstraintSatisfied(Function constraint, Term scope, Substitution aNext) {
    Term args = scope.substitute(aNext);
    Term result = constraint.apply(args);
    
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + constraint);
        Logger.msg(this.loggerName, "Result: " + result);
    }
    
    return result.getBooleanValue();
}

private Substitution solveRecursively(List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, 
        Map<Term,List<Term>> C_scope, Substitution aNext) {
    Substitution solution = solve(X, D, C_map, C_scope, aNext);
    if (solution != null) {
        return solution;
    }
    return null;
}