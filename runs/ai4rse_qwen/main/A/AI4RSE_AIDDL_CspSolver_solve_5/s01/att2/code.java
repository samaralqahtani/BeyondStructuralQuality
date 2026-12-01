private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
    if ( X.isEmpty() ) {
        return handleEmptyX(a);
    }
    
    Term x = extractFirstTerm(X);
    logCurrentState(a, x);
    
    Substitution result = tryAllValuesForTerm(X, D, C_map, C_scope, a, x);
    
    restoreTermAndReturn(X, x);
    return result;
}

private Substitution handleEmptyX(Substitution a) {
    if ( verbose >= 1 ) {
        Logger.msg(this.loggerName, "solution="+a);
    }
    return a;
}

private Term extractFirstTerm(List<Term> X) {
    Term x = X.get(0);
    X.remove(0);
    return x;
}

private void logCurrentState(Substitution a, Term x) {
    if ( verbose >= 1 ) {
        Logger.msg(this.loggerName, "a="+a);
        Logger.msg(this.loggerName, "x="+x);
        Logger.incDepth();
    }
}

private Substitution tryAllValuesForTerm(List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, 
                                        Map<Term,List<Term>> C_scope, Substitution a, Term x) {
    for ( Term v : D.get(x) ) {
        Substitution candidateResult = processTermCandidate(X, D, C_map, C_scope, a, x, v);
        if ( candidateResult != null ) {
            return candidateResult;
        }
    }
    return null;
}

private Substitution processTermCandidate(List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, 
                                         Map<Term,List<Term>> C_scope, Substitution a, Term x, Term v) {
    if ( verbose >= 1 ) Logger.msg(this.loggerName, "v="+v);
    
    Substitution a_next = a.copy();
    a_next.add(x, v);
    
    if ( verbose >= 1 ) Logger.incDepth();
    
    if (areConstraintsSatisfied(C_map, C_scope, x, a_next)) {
        Substitution solution = solve(X, D, C_map, C_scope, a_next);
        if ( verbose >= 1 ) Logger.decDepth();
        return solution;
    }
    
    if ( verbose >= 1 ) Logger.decDepth();
    return null;
}

private boolean areConstraintsSatisfied(Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, 
                                      Term x, Substitution a_next) {
    List<Function> C_x = C_map.getOrDefault(x, EmptyList);
    List<Term> C_scopes_x = C_scope.getOrDefault(x, EmptyTermList);
    
    for ( int i = 0 ; i < C_x.size() ; i++ ) {
        Function c_fun = C_x.get(i);
        Term args = C_scopes_x.get(i).substitute(a_next);
        Term result = c_fun.apply(args);
        
        logConstraintEvaluation(c_fun, result);
        
        if ( !result.getBooleanValue() ) {
            return false;
        }
    }
    return true;
}

private void logConstraintEvaluation(Function c_fun, Term result) {
    if ( verbose >= 1 ) {
        Logger.msg(this.loggerName, "Constraint: " + c_fun);
        Logger.msg(this.loggerName, "Result: " + result);                    
    }
}

private void restoreTermAndReturn(List<Term> X, Term x) {
    X.add(x);
    if ( verbose >= 1 ) Logger.decDepth();
}