private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
    if ( X.isEmpty() ) {
        logSolutionIfVerbose(a);
        return a;
    }
    
    Term currentVar = X.remove(0);
    logVariableProcessingIfVerbose(a, currentVar);
    
    for ( Term value : D.get(currentVar) ) {
        logValueIfVerbose(value);
        
        Substitution nextAssignment = a.copy();
        nextAssignment.add(currentVar, value);
        
        if ( checkConstraintsForVariable(currentVar, C_map, C_scope, nextAssignment) ) {
            Substitution solution = solve(X, D, C_map, C_scope, nextAssignment);
            if ( solution != null ) {
                logDepthDecrementIfVerbose();
                return solution;
            }
        }
    }
    
    X.add(0, currentVar);
    logDepthDecrementIfVerbose();
    return null;
}

private void logSolutionIfVerbose(Substitution assignment) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "solution=" + assignment);
    }
}

private void logVariableProcessingIfVerbose(Substitution assignment, Term variable) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "a=" + assignment);
        Logger.msg(loggerName, "x=" + variable);
        Logger.incDepth();
    }
}

private void logValueIfVerbose(Term value) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "v=" + value);
    }
}

private void logDepthDecrementIfVerbose() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}

private boolean checkConstraintsForVariable(Term variable, Map<Term,List<Function>> constraintMap, 
                                          Map<Term,List<Term>> constraintScope, Substitution assignment) {
    List<Function> constraints = constraintMap.getOrDefault(variable, EmptyList);
    List<Term> scopes = constraintScope.getOrDefault(variable, EmptyTermList);
    
    if (verbose >= 1) Logger.incDepth();
    
    boolean allSatisfied = true;
    for (int i = 0; i < constraints.size(); i++) {
        Term result = evaluateConstraint(constraints.get(i), scopes.get(i), assignment);
        if (verbose >= 1) {
            Logger.msg(loggerName, "Constraint: " + constraints.get(i));
            Logger.msg(loggerName, "Result: " + result);
        }
        if (!result.getBooleanValue()) {
            allSatisfied = false;
            break;
        }
    }
    
    if (verbose >= 1) Logger.decDepth();
    return allSatisfied;
}

private Term evaluateConstraint(Function constraintFunction, Term scope, Substitution assignment) {
    return constraintFunction.apply(scope.substitute(assignment));
}