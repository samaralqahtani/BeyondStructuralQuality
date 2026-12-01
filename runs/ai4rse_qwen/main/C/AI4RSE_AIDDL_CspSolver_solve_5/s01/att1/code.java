private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, 
                          Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        logSolution(a);
        return a;
    }
    
    Term x = extractVariable(X);
    logVariableProcessing(a, x);
    
    for (Term v : D.get(x)) {
        if (verbose >= 1) Logger.msg(this.loggerName, "v=" + v);
        
        Substitution aNext = createNextAssignment(a, x, v);
        if (checkConstraints(x, C_map, C_scope, aNext)) {
            Substitution solution = solve(X, D, C_map, C_scope, aNext);
            if (solution != null) {
                if (verbose >= 1) Logger.decDepth();
                return solution;
            }
        }
    }
    
    X.add(x);
    if (verbose >= 1) Logger.decDepth();
    return null;
}

private void logSolution(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
}

private Term extractVariable(List<Term> X) {
    Term x = X.get(0);
    X.remove(0);
    return x;
}

private void logVariableProcessing(Substitution a, Term x) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + x);
        Logger.incDepth();
    }
}

private Substitution createNextAssignment(Substitution a, Term x, Term v) {
    Substitution aNext = a.copy();
    aNext.add(x, v);
    
    if (verbose >= 1) Logger.incDepth();
    
    return aNext;
}

private boolean checkConstraints(Term x, Map<Term, List<Function>> C_map, 
                               Map<Term, List<Term>> C_scope, Substitution aNext) {
    List<Function> constraints = C_map.getOrDefault(x, EmptyList);
    List<Term> constraintScopes = C_scope.getOrDefault(x, EmptyTermList);
    
    for (int i = 0; i < constraints.size(); i++) {
        Function constraintFunction = constraints.get(i);
        Term args = constraintScopes.get(i).substitute(aNext);
        Term result = constraintFunction.apply(args);
        
        if (verbose >= 1) {
            Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
            Logger.msg(this.loggerName, "Result: " + result);
        }
        
        if (!result.getBooleanValue()) {
            if (verbose >= 1) Logger.decDepth();
            return false;
        }
    }
    
    if (verbose >= 1) Logger.decDepth();
    return true;
}