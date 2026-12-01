private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleEmptyVariables(a);
    }
    
    Term currentVariable = X.remove(0);
    logVariableInfo(a, currentVariable);
    
    try {
        return processVariableAssignments(X, D, C_map, C_scope, a, currentVariable);
    } finally {
        X.add(0, currentVariable);
        decrementLogDepthIfNeeded();
    }
}

private Substitution handleEmptyVariables(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
    return a;
}

private void logVariableInfo(Substitution a, Term currentVariable) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + currentVariable);
        Logger.incDepth();
    }
}

private Substitution processVariableAssignments(List<Term> X, Map<Term, List<Term>> D, 
                                                Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, 
                                                Substitution a, Term currentVariable) {
    for (Term value : D.get(currentVariable)) {
        Substitution nextSubstitution = createAndExtendSubstitution(a, currentVariable, value);
        
        if (checkConstraintsForVariable(currentVariable, C_map, C_scope, nextSubstitution)) {
            Substitution solution = solve(X, D, C_map, C_scope, nextSubstitution);
            if (solution != null) {
                return solution;
            }
        }
    }
    return null;
}

private Substitution createAndExtendSubstitution(Substitution a, Term variable, Term value) {
    Substitution nextSubstitution = a.copy();
    nextSubstitution.add(variable, value);
    
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "v=" + value);
        Logger.incDepth();
    }
    
    return nextSubstitution;
}

private boolean checkConstraintsForVariable(Term variable, Map<Term, List<Function>> C_map, 
                                           Map<Term, List<Term>> C_scope, Substitution substitution) {
    List<Function> constraints = C_map.getOrDefault(variable, EmptyList);
    List<Term> constraintScopes = C_scope.getOrDefault(variable, EmptyTermList);
    
    boolean satisfied = processAllConstraints(constraints, constraintScopes, substitution);
    
    if (verbose >= 1) {
        Logger.decDepth();
    }
    
    return satisfied;
}

private boolean processAllConstraints(List<Function> constraints, List<Term> constraintScopes, Substitution substitution) {
    for (int i = 0; i < constraints.size(); i++) {
        Function constraintFunction = constraints.get(i);
        Term arguments = constraintScopes.get(i).substitute(substitution);
        
        Term result = constraintFunction.apply(arguments);
        
        if (verbose >= 1) {
            Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
            Logger.msg(this.loggerName, "Result: " + result);
        }
        
        if (!result.getBooleanValue()) {
            if (verbose >= 1) {
                Logger.decDepth();
            }
            return false;
        }
    }
    return true;
}

private void decrementLogDepthIfNeeded() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}