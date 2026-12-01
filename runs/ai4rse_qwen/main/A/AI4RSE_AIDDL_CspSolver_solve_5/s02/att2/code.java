private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
    if ( X.isEmpty() ) {
        logSolution(a);
        return a;
    }
    
    Term x = extractFirstTerm(X);
    logVariableAssignment(a, x);
    
    Substitution result = tryAllValuesForTerm(X, D, C_map, C_scope, a, x);
    
    X.add(x);
    logExit();
    return result;
}

private Substitution tryAllValuesForTerm(List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, 
                                        Map<Term,List<Term>> C_scope, Substitution a, Term x) {
    for ( Term v : D.get(x) ) {
        logTermEvaluation(v);
        Substitution a_next = createNextSubstitution(a, x, v);
        
        if ( areConstraintsSatisfied(C_map, C_scope, x, a_next) ) {
            Substitution solution = solve(X, D, C_map, C_scope, a_next);
            if ( solution != null ) {
                return solution;
            }
        }
    }
    return null;
}

private void logSolution(Substitution a) {
    if ( verbose >= 1 ) {
        Logger.msg(this.loggerName, "solution="+a);
    }
}

private Term extractFirstTerm(List<Term> X) {
    Term x = X.get(0);
    X.remove(0);
    return x;
}

private void logVariableAssignment(Substitution a, Term x) {
    if ( verbose >= 1 ) {
        Logger.msg(this.loggerName, "a="+a);
        Logger.msg(this.loggerName, "x="+x);
        Logger.incDepth();
    }
}

private void logTermEvaluation(Term v) {
    if ( verbose >= 1 ) {
        Logger.msg(this.loggerName, "v="+v);
        Logger.incDepth();
    }
}

private Substitution createNextSubstitution(Substitution a, Term x, Term v) {
    Substitution a_next = a.copy();
    a_next.add(x, v);
    return a_next;
}

private boolean areConstraintsSatisfied(Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Term x, Substitution a_next) {
    if ( verbose >= 1 ) Logger.incDepth();
    
    List<Function> C_x = C_map.getOrDefault(x, EmptyList);
    List<Term> C_scopes_x = C_scope.getOrDefault(x, EmptyTermList);
    
    boolean satisfied = checkEachConstraint(C_x, C_scopes_x, a_next);
    
    if ( verbose >= 1 ) Logger.decDepth();
    return satisfied;
}

private boolean checkEachConstraint(List<Function> C_x, List<Term> C_scopes_x, Substitution a_next) {
    for ( int i = 0 ; i < C_x.size() ; i++ ) {
        Function c_fun = C_x.get(i);
        Term args = C_scopes_x.get(i).substitute(a_next);
        Term result = c_fun.apply(args);
        
        logConstraintResult(c_fun, result);
        
        if ( !result.getBooleanValue() ) {
            return false;
        }
    }
    return true;
}

private void logConstraintResult(Function c_fun, Term result) {
    if ( verbose >= 1 ) {
        Logger.msg(this.loggerName, "Constraint: " + c_fun);
        Logger.msg(this.loggerName, "Result: " + result);                    
    }
}

private void logExit() {
    if ( verbose >= 1 ) Logger.decDepth();
}