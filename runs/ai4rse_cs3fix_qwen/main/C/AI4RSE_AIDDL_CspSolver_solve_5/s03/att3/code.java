private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
    if ( X.isEmpty() ) {
        return handleEmptyVariables(a);
    }
    
    Term x = X.remove(0);
    logVariableInfo(a, x);
    
    try {
        Substitution result = processVariableValues(X, D, C_map, C_scope, a, x);
        if (result != null) {
            return result;
        }
    } finally {
        X.add(0, x);
        decrementLogDepth();
    }
    
    return null;
}

private Substitution handleEmptyVariables(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
    return a;
}

private void logVariableInfo(Substitution a, Term x) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + x);
        Logger.incDepth();
    }
}

private Substitution processVariableValues(List<Term> X, Map<Term,List<Term>> D, 
        Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, 
        Substitution a, Term x) {
    
    for (Term v : D.get(x)) {
        if (verbose >= 1) {
            Logger.msg(this.loggerName, "v=" + v);
        }
        
        Substitution nextSubstitution = createNextSubstitution(a, x, v);
        
        if (areConstraintsSatisfied(x, C_map, C_scope, nextSubstitution)) {
            Substitution solution = solve(X, D, C_map, C_scope, nextSubstitution);
            if (solution != null) {
                return solution;
            }
        }
    }
    
    return null;
}

private Substitution createNextSubstitution(Substitution a, Term x, Term v) {
    Substitution a_next = a.copy();
    a_next.add(x, v);
    if (verbose >= 1) {
        Logger.incDepth();
    }
    return a_next;
}

private boolean areConstraintsSatisfied(Term x, Map<Term,List<Function>> C_map, 
        Map<Term,List<Term>> C_scope, Substitution substitution) {
    
    try {
        List<Function> constraints = C_map.getOrDefault(x, EmptyList);
        List<Term> constraintScopes = C_scope.getOrDefault(x, EmptyTermList);
        
        return checkAllConstraints(constraints, constraintScopes, substitution);
    } finally {
        if (verbose >= 1) {
            Logger.decDepth();
        }
    }
}

private boolean checkAllConstraints(List<Function> constraints, List<Term> constraintScopes, 
        Substitution substitution) {
    
    for (int i = 0; i < constraints.size(); i++) {
        Function constraintFunction = constraints.get(i);
        Term args = constraintScopes.get(i).substitute(substitution);
        Term result = constraintFunction.apply(args);
        
        logConstraintResult(constraintFunction, result);
        
        if (!result.getBooleanValue()) {
            return false;
        }
    }
    
    return true;
}

private void logConstraintResult(Function constraintFunction, Term result) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
        Logger.msg(this.loggerName, "Result: " + result);
    }
}

private void decrementLogDepth() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}