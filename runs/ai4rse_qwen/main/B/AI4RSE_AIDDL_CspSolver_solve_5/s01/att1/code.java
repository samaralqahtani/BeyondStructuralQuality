private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, 
                          Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        logSolution(a);
        return a;
    }
    
    Term variable = extractVariable(X);
    logVariableAssignment(a, variable);
    
    for (Term value : D.get(variable)) {
        logValue(value);
        
        Substitution nextAssignment = createNextAssignment(a, variable, value);
        if (checkConstraints(variable, C_map, C_scope, nextAssignment)) {
            Substitution solution = solve(X, D, C_map, C_scope, nextAssignment);
            if (solution != null) {
                return solution;
            }
        }
    }
    
    X.add(variable);
    if (verbose >= 1) Logger.decDepth();
    return null;
}

private Term extractVariable(List<Term> X) {
    Term x = X.get(0);
    X.remove(0);
    return x;
}

private void logSolution(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
}

private void logVariableAssignment(Substitution a, Term x) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + x);
        Logger.incDepth();
    }
}

private void logValue(Term v) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "v=" + v);
    }
}

private Substitution createNextAssignment(Substitution a, Term variable, Term value) {
    Substitution a_next = a.copy();
    a_next.add(variable, value);
    if (verbose >= 1) Logger.incDepth();
    return a_next;
}

private boolean checkConstraints(Term variable, Map<Term, List<Function>> C_map, 
                                Map<Term, List<Term>> C_scope, Substitution assignment) {
    List<Function> constraints = C_map.getOrDefault(variable, EmptyList);
    List<Term> constraintScopes = C_scope.getOrDefault(variable, EmptyTermList);
    
    for (int i = 0; i < constraints.size(); i++) {
        Function constraintFunction = constraints.get(i);
        Term args = constraintScopes.get(i).substitute(assignment);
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