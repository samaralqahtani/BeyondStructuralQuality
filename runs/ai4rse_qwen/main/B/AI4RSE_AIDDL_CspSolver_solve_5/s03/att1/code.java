private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        logSolution(a);
        return a;
    }
    
    Term x = extractNextVariable(X);
    logVariableAssignment(a, x);
    
    for (Term v : D.get(x)) {
        logCurrentValue(v);
        
        Substitution a_next = createNextSubstitution(a, x, v);
        
        if (areConstraintsSatisfied(x, C_map, C_scope, a_next)) {
            Substitution solution = solve(X, D, C_map, C_scope, a_next);
            if (solution != null) {
                logBacktrack();
                return solution;
            }
        }
    }
    
    X.add(x);
    logBacktrack();
    return null;
}

private void logSolution(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
}

private Term extractNextVariable(List<Term> X) {
    Term x = X.get(0);
    X.remove(0);
    return x;
}

private void logVariableAssignment(Substitution a, Term x) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + x);
        Logger.incDepth();
    }
}

private void logCurrentValue(Term v) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "v=" + v);
    }
}

private Substitution createNextSubstitution(Substitution a, Term x, Term v) {
    Substitution a_next = a.copy();
    a_next.add(x, v);
    
    if (verbose >= 1) {
        Logger.incDepth();
    }
    
    return a_next;
}

private boolean areConstraintsSatisfied(Term x, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a_next) {
    List<Function> C_x = C_map.getOrDefault(x, EmptyList);
    List<Term> C_scopes_x = C_scope.getOrDefault(x, EmptyTermList);
    
    for (int i = 0; i < C_x.size(); i++) {
        Function c_fun = C_x.get(i);
        Term args = C_scopes_x.get(i).substitute(a_next);
        Term result = c_fun.apply(args);
        
        if (verbose >= 1) {
            Logger.msg(this.loggerName, "Constraint: " + c_fun);
            Logger.msg(this.loggerName, "Result: " + result);
        }
        
        if (!result.getBooleanValue()) {
            if (verbose >= 1) {
                Logger.decDepth();
            }
            return false;
        }
    }
    
    if (verbose >= 1) {
        Logger.decDepth();
    }
    return true;
}

private void logBacktrack() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}