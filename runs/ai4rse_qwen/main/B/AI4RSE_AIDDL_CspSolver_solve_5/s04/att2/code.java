private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, 
                          Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleEmptyVariables(a);
    }
    
    VariableContext context = new VariableContext(X, a);
    logVariableContext(context);
    
    for (Term value : D.get(context.currentVar)) {
        if (processValue(context, value, D, C_map, C_scope)) {
            return context.solution;
        }
    }
    
    restoreVariableState(X, context.currentVar);
    return null;
}

private Substitution handleEmptyVariables(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
    return a;
}

private void logVariableContext(VariableContext context) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + context.assignment);
        Logger.msg(this.loggerName, "x=" + context.currentVar);
        Logger.incDepth();
    }
}

private boolean processValue(VariableContext context, Term value, Map<Term, List<Term>> D,
                           Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope) {
    if (verbose >= 1) Logger.msg(this.loggerName, "v=" + value);
    
    Substitution nextAssignment = context.assignment.copy();
    nextAssignment.add(context.currentVar, value);
    
    if (checkConstraints(context.currentVar, C_map, C_scope, nextAssignment)) {
        context.solution = solve(context.remainingVars, D, C_map, C_scope, nextAssignment);
        if (context.solution != null) {
            if (verbose >= 1) Logger.decDepth();
            return true;
        }
    }
    return false;
}

private boolean checkConstraints(Term variable, Map<Term, List<Function>> C_map, 
                               Map<Term, List<Term>> C_scope, Substitution assignment) {
    List<Function> constraints = C_map.getOrDefault(variable, EmptyList);
    List<Term> constraintScopes = C_scope.getOrDefault(variable, EmptyTermList);
    
    if (verbose >= 1) Logger.incDepth();
    
    try {
        for (int i = 0; i < constraints.size(); i++) {
            if (!evaluateConstraint(constraints.get(i), constraintScopes.get(i), assignment)) {
                if (verbose >= 1) Logger.decDepth();
                return false;
            }
        }
        return true;
    } finally {
        if (verbose >= 1) Logger.decDepth();
    }
}

private boolean evaluateConstraint(Function constraintFunction, Term scope, Substitution assignment) {
    Term args = scope.substitute(assignment);
    Term result = constraintFunction.apply(args);
    
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
        Logger.msg(this.loggerName, "Result: " + result);
    }
    
    return result.getBooleanValue();
}

private void restoreVariableState(List<Term> X, Term variable) {
    X.add(variable);
    if (verbose >= 1) Logger.decDepth();
}

private static class VariableContext {
    final Term currentVar;
    final List<Term> remainingVars;
    final Substitution assignment;
    Substitution solution;
    
    VariableContext(List<Term> variables, Substitution assignment) {
        this.currentVar = variables.remove(0);
        this.remainingVars = variables;
        this.assignment = assignment;
    }
}