private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, 
                          Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleSolutionFound(a);
    }
    
    Term variable = X.remove(0);
    logVariableProcessing(a, variable);
    
    Substitution result = tryValuesForVariable(X, D, C_map, C_scope, a, variable);
    
    X.add(0, variable);
    decreaseLogDepthIfNeeded();
    
    return result;
}

private Substitution handleSolutionFound(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
    return a;
}

private void logVariableProcessing(Substitution a, Term variable) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + variable);
        Logger.incDepth();
    }
}

private Substitution tryValuesForVariable(List<Term> X, Map<Term, List<Term>> D, 
                                         Map<Term, List<Function>> C_map, 
                                         Map<Term, List<Term>> C_scope, 
                                         Substitution a, Term variable) {
    for (Term value : D.get(variable)) {
        if (verbose >= 1) {
            Logger.msg(this.loggerName, "v=" + value);
        }
        
        Substitution nextAssignment = createExtendedAssignment(a, variable, value);
        if (areConstraintsSatisfied(variable, C_map, C_scope, nextAssignment)) {
            Substitution solution = solve(X, D, C_map, C_scope, nextAssignment);
            if (solution != null) {
                return solution;
            }
        }
    }
    return null;
}

private Substitution createExtendedAssignment(Substitution a, Term variable, Term value) {
    Substitution a_next = a.copy();
    a_next.add(variable, value);
    if (verbose >= 1) {
        Logger.incDepth();
    }
    return a_next;
}

private boolean areConstraintsSatisfied(Term variable, Map<Term, List<Function>> C_map, 
                                       Map<Term, List<Term>> C_scope, Substitution assignment) {
    List<Function> constraints = C_map.getOrDefault(variable, EmptyList);
    List<Term> constraintScopes = C_scope.getOrDefault(variable, EmptyTermList);
    
    boolean allSatisfied = checkAllConstraints(constraints, constraintScopes, assignment);
    
    if (verbose >= 1) {
        Logger.decDepth();
    }
    
    return allSatisfied;
}

private boolean checkAllConstraints(List<Function> constraints, List<Term> constraintScopes, 
                                  Substitution assignment) {
    for (int i = 0; i < constraints.size(); i++) {
        Function constraintFunction = constraints.get(i);
        Term args = constraintScopes.get(i).substitute(assignment);
        Term result = constraintFunction.apply(args);
        
        if (verbose >= 1) {
            Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
            Logger.msg(this.loggerName, "Result: " + result);
        }
        
        if (!result.getBooleanValue()) {
            return false;
        }
    }
    return true;
}

private void decreaseLogDepthIfNeeded() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}