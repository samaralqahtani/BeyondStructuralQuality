private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
    if ( X.isEmpty() ) {
        return handleEmptyX(a);
    }
    
    Term x = X.remove(0);
    logBeforeProcessing(a, x);
    
    Substitution result = processTermValues(X, D, C_map, C_scope, a, x);
    
    X.add(0, x);
    logAfterProcessing();
    return result;
}

private Substitution handleEmptyX(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
    return a;
}

private void logBeforeProcessing(Substitution a, Term x) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + x);
        Logger.incDepth();
    }
}

private Substitution processTermValues(List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, 
                                      Map<Term,List<Term>> C_scope, Substitution a, Term x) {
    for (Term v : D.get(x)) {
        if (verbose >= 1) {
            Logger.msg(this.loggerName, "v=" + v);
        }
        
        Substitution aNext = createNextSubstitution(a, x, v);
        if (checkConstraints(x, C_map, C_scope, aNext)) {
            Substitution solution = solve(X, D, C_map, C_scope, aNext);
            if (solution != null) {
                return solution;
            }
        }
    }
    return null;
}

private Substitution createNextSubstitution(Substitution a, Term x, Term v) {
    Substitution aNext = a.copy();
    aNext.add(x, v);
    return aNext;
}

private boolean checkConstraints(Term x, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution aNext) {
    if (verbose >= 1) Logger.incDepth();
    
    List<Function> constraints = C_map.getOrDefault(x, Collections.emptyList());
    List<Term> scopes = C_scope.getOrDefault(x, Collections.emptyList());
    
    boolean satisfied = evaluateConstraints(constraints, scopes, aNext);
    
    if (verbose >= 1) Logger.decDepth();
    return satisfied;
}

private boolean evaluateConstraints(List<Function> constraints, List<Term> scopes, Substitution aNext) {
    for (int i = 0; i < constraints.size(); i++) {
        Function constraint = constraints.get(i);
        Term scope = scopes.get(i);
        
        Term args = scope.substitute(aNext);
        Term result = constraint.apply(args);
        
        if (verbose >= 1) {
            Logger.msg(this.loggerName, "Constraint: " + constraint);
            Logger.msg(this.loggerName, "Result: " + result);
        }
        
        if (!result.getBooleanValue()) {
            return false;
        }
    }
    return true;
}

private void logAfterProcessing() {
    if (verbose >= 1) Logger.decDepth();
}