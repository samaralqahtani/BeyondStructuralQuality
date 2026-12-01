private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleEmptyVariables(a);
    }
    
    Term variable = extractNextVariable(X);
    logVariableProcessing(a, variable);
    
    Substitution solution = tryValuesForVariable(variable, X, D, C_map, C_scope, a);
    
    X.add(variable);
    if (verbose >= 1) Logger.decDepth();
    return solution;
}

private Substitution handleEmptyVariables(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
    return a;
}

private Term extractNextVariable(List<Term> X) {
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

private Substitution tryValuesForVariable(Term variable, List<Term> X, Map<Term, List<Term>> D, 
                                         Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, 
                                         Substitution a) {
    for (Term value : D.get(variable)) {
        if (verbose >= 1) Logger.msg(this.loggerName, "v=" + value);
        
        Substitution nextAssignment = createNextAssignment(a, variable, value);
        
        if (areVariableConstraintsSatisfied(variable, C_map, C_scope, nextAssignment)) {
            Substitution solution = solve(X, D, C_map, C_scope, nextAssignment);
            if (solution != null) {
                return solution;
            }
        }
    }
    return null;
}

private Substitution createNextAssignment(Substitution a, Term variable, Term value) {
    Substitution a_next = a.copy();
    a_next.add(variable, value);
    
    if (verbose >= 1) Logger.incDepth();
    return a_next;
}

private boolean areVariableConstraintsSatisfied(Term variable, Map<Term, List<Function>> C_map, 
                                                Map<Term, List<Term>> C_scope, Substitution assignment) {
    List<Function> constraintFunctions = C_map.getOrDefault(variable, EmptyList);
    List<Term> constraintScopes = C_scope.getOrDefault(variable, EmptyTermList);
    
    boolean satisfied = evaluateAllConstraints(constraintFunctions, constraintScopes, assignment);
    
    if (verbose >= 1) Logger.decDepth();
    return satisfied;
}

private boolean evaluateAllConstraints(List<Function> constraintFunctions, List<Term> constraintScopes, Substitution assignment) {
    for (int i = 0; i < constraintFunctions.size(); i++) {
        if (!evaluateSingleConstraint(constraintFunctions.get(i), constraintScopes.get(i), assignment)) {
            return false;
        }
    }
    return true;
}

private boolean evaluateSingleConstraint(Function constraintFunction, Term scope, Substitution assignment) {
    Term arguments = scope.substitute(assignment);
    Term result = constraintFunction.apply(arguments);
    
    logConstraintEvaluation(constraintFunction, result);
    
    return result.getBooleanValue();
}

private void logConstraintEvaluation(Function constraintFunction, Term result) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
        Logger.msg(this.loggerName, "Result: " + result);
    }
}