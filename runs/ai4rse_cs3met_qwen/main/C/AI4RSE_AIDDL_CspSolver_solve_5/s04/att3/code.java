private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleEmptyVariables(a);
    }
    
    VariableContext context = createContext(X);
    logVariableProcessing(context, a);
    
    return processVariableValues(context, D, C_map, C_scope, a);
}

private Substitution handleEmptyVariables(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
    return a;
}

private VariableContext createContext(List<Term> variables) {
    Term variable = variables.get(0);
    variables.remove(0);
    return new VariableContext(variable);
}

private void logVariableProcessing(VariableContext context, Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + context.variable);
        Logger.incDepth();
    }
}

private Substitution processVariableValues(VariableContext context, Map<Term, List<Term>> D, 
                                         Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, 
                                         Substitution a) {
    for (Term value : D.get(context.variable)) {
        SubstitutionResult result = createAndValidateAssignment(context, a, value, C_map, C_scope);
        
        if (result.isValid) {
            Substitution solution = solve(result.remainingVariables, D, C_map, C_scope, result.assignment);
            if (solution != null) {
                handleSolutionFound();
                return solution;
            }
        }
    }
    
    handleBacktrack(context, a);
    return null;
}

private SubstitutionResult createAndValidateAssignment(VariableContext context, Substitution a, Term value,
                                                     Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope) {
    if (verbose >= 1) Logger.msg(this.loggerName, "v=" + value);
    
    Substitution nextAssignment = a.copy();
    nextAssignment.add(context.variable, value);
    
    List<Term> remainingVariables = new ArrayList<>();
    remainingVariables.add(context.variable);
    
    boolean isValid = checkVariableConstraints(context.variable, C_map, C_scope, nextAssignment);
    
    return new SubstitutionResult(remainingVariables, nextAssignment, isValid);
}

private boolean checkVariableConstraints(Term variable, Map<Term, List<Function>> constraintMap,
                                       Map<Term, List<Term>> scopeMap, Substitution assignment) {
    List<Function> constraints = constraintMap.getOrDefault(variable, EmptyList);
    List<Term> scopes = scopeMap.getOrDefault(variable, EmptyTermList);
    
    if (verbose >= 1) Logger.incDepth();
    
    for (int i = 0; i < constraints.size(); i++) {
        if (!evaluateSingleConstraint(constraints.get(i), scopes.get(i), assignment)) {
            if (verbose >= 1) Logger.decDepth();
            return false;
        }
    }
    
    if (verbose >= 1) Logger.decDepth();
    return true;
}

private boolean evaluateSingleConstraint(Function constraint, Term scope, Substitution assignment) {
    Term arguments = scope.substitute(assignment);
    Term result = constraint.apply(arguments);
    
    logConstraintEvaluation(constraint, result);
    return result.getBooleanValue();
}

private void logConstraintEvaluation(Function constraint, Term result) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + constraint);
        Logger.msg(this.loggerName, "Result: " + result);
    }
}

private void handleSolutionFound() {
    if (verbose >= 1) Logger.decDepth();
}

private void handleBacktrack(VariableContext context, Substitution a) {
    if (verbose >= 1) Logger.decDepth();
}

private static class VariableContext {
    final Term variable;
    
    VariableContext(Term variable) {
        this.variable = variable;
    }
}

private static class SubstitutionResult {
    final List<Term> remainingVariables;
    final Substitution assignment;
    final boolean isValid;
    
    SubstitutionResult(List<Term> remainingVariables, Substitution assignment, boolean isValid) {
        this.remainingVariables = remainingVariables;
        this.assignment = assignment;
        this.isValid = isValid;
    }
}