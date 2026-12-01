private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleEmptyVariables(a);
    }
    
    VariableContext context = createContext(X);
    logVariableContext(context, a);
    
    return processVariableValues(context, D, C_map, C_scope, a);
}

private Substitution handleEmptyVariables(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "solution=" + a);
    }
    return a;
}

private VariableContext createContext(List<Term> X) {
    Term x = X.remove(0);
    return new VariableContext(x, X);
}

private void logVariableContext(VariableContext context, Substitution a) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "a=" + a);
        Logger.msg(loggerName, "x=" + context.variable);
        Logger.incDepth();
    }
}

private Substitution processVariableValues(VariableContext context, Map<Term, List<Term>> D, 
                                          Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, 
                                          Substitution a) {
    for (Term value : D.get(context.variable)) {
        Substitution result = processSingleValue(context, value, D, C_map, C_scope, a);
        if (result != null) {
            return handleSolutionFound(context, result);
        }
    }
    
    return handleNoSolution(context);
}

private Substitution processSingleValue(VariableContext context, Term value, 
                                       Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, 
                                       Map<Term, List<Term>> C_scope, Substitution a) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "v=" + value);
    }
    
    Substitution nextSubstitution = buildNextSubstitution(a, context.variable, value);
    
    if (checkConstraints(context.variable, nextSubstitution, C_map, C_scope)) {
        context.remainingVariables.add(0, context.variable);
        Substitution solution = solve(context.remainingVariables, D, C_map, C_scope, nextSubstitution);
        context.remainingVariables.remove(0);
        
        if (solution != null) {
            return solution;
        }
    }
    
    return null;
}

private Substitution buildNextSubstitution(Substitution a, Term variable, Term value) {
    Substitution next = a.copy();
    next.add(variable, value);
    
    if (verbose >= 1) {
        Logger.incDepth();
    }
    
    return next;
}

private boolean checkConstraints(Term variable, Substitution substitution, 
                                Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope) {
    List<Function> constraints = C_map.getOrDefault(variable, EmptyList);
    List<Term> scopes = C_scope.getOrDefault(variable, EmptyTermList);
    
    for (int i = 0; i < constraints.size(); i++) {
        if (!evaluateConstraint(constraints.get(i), scopes.get(i), substitution)) {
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

private boolean evaluateConstraint(Function constraint, Term scope, Substitution substitution) {
    Term args = scope.substitute(substitution);
    Term result = constraint.apply(args);
    
    if (verbose >= 1) {
        Logger.msg(loggerName, "Constraint: " + constraint);
        Logger.msg(loggerName, "Result: " + result);
    }
    
    return result.getBooleanValue();
}

private Substitution handleSolutionFound(VariableContext context, Substitution solution) {
    if (verbose >= 1) {
        Logger.decDepth();
    }
    return solution;
}

private Substitution handleNoSolution(VariableContext context) {
    context.remainingVariables.add(0, context.variable);
    
    if (verbose >= 1) {
        Logger.decDepth();
    }
    return null;
}

private static class VariableContext {
    final Term variable;
    final List<Term> remainingVariables;
    
    VariableContext(Term variable, List<Term> remainingVariables) {
        this.variable = variable;
        this.remainingVariables = remainingVariables;
    }
}