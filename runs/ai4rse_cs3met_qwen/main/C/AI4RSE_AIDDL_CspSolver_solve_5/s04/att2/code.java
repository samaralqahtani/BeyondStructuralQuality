private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleBaseCase(a);
    }
    
    Term variable = extractVariable(X);
    logProcessingStart(a, variable);
    
    for (Term value : D.get(variable)) {
        if (verbose >= 1) Logger.msg(this.loggerName, "v=" + value);
        
        Substitution nextAssignment = createAssignment(a, variable, value);
        
        if (checkConstraints(variable, C_map, C_scope, nextAssignment)) {
            Substitution solution = solve(X, D, C_map, C_scope, nextAssignment);
            if (solution != null) {
                if (verbose >= 1) Logger.decDepth();
                return solution;
            }
        }
    }
    
    X.add(variable);
    if (verbose >= 1) Logger.decDepth();
    return null;
}

private Substitution handleBaseCase(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
    return a;
}

private Term extractVariable(List<Term> variables) {
    Term variable = variables.get(0);
    variables.remove(0);
    return variable;
}

private void logProcessingStart(Substitution a, Term variable) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + variable);
        Logger.incDepth();
    }
}

private Substitution createAssignment(Substitution current, Term variable, Term value) {
    Substitution next = current.copy();
    next.add(variable, value);
    
    if (verbose >= 1) Logger.incDepth();
    return next;
}

private boolean checkConstraints(Term variable, Map<Term, List<Function>> constraintMap, 
                                Map<Term, List<Term>> scopeMap, Substitution assignment) {
    List<Function> constraints = constraintMap.getOrDefault(variable, EmptyList);
    List<Term> scopes = scopeMap.getOrDefault(variable, EmptyTermList);
    
    for (int i = 0; i < constraints.size(); i++) {
        if (!evaluateConstraint(constraints.get(i), scopes.get(i), assignment)) {
            if (verbose >= 1) Logger.decDepth();
            return false;
        }
    }
    
    if (verbose >= 1) Logger.decDepth();
    return true;
}

private boolean evaluateConstraint(Function constraint, Term scope, Substitution assignment) {
    Term arguments = scope.substitute(assignment);
    Term result = constraint.apply(arguments);
    
    logConstraintResult(constraint, result);
    return result.getBooleanValue();
}

private void logConstraintResult(Function constraint, Term result) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + constraint);
        Logger.msg(this.loggerName, "Result: " + result);
    }
}