private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, 
                          Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleEmptyVariables(a);
    }
    
    VariableContext context = new VariableContext(X, a);
    logVariableProcessing(context);
    
    return processVariableValues(context, D, C_map, C_scope);
}

private Substitution handleEmptyVariables(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
    return a;
}

private Substitution processVariableValues(VariableContext context, Map<Term, List<Term>> D, 
                                         Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope) {
    for (Term value : D.get(context.variable)) {
        if (processValue(context, value, C_map, C_scope)) {
            Substitution solution = solve(context.remainingVariables, D, C_map, C_scope, context.nextAssignment);
            if (solution != null) {
                if (verbose >= 1) Logger.decDepth();
                return solution;
            }
        }
    }
    
    context.restoreVariable();
    if (verbose >= 1) Logger.decDepth();
    return null;
}

private boolean processValue(VariableContext context, Term value, Map<Term, List<Function>> C_map, 
                           Map<Term, List<Term>> C_scope) {
    if (verbose >= 1) Logger.msg(this.loggerName, "v=" + value);
    
    context.createNextAssignment(value);
    return checkConstraints(context.variable, C_map, C_scope, context.nextAssignment);
}

private void logVariableProcessing(VariableContext context) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + context.assignment);
        Logger.msg(this.loggerName, "x=" + context.variable);
        Logger.incDepth();
    }
}

private boolean checkConstraints(Term variable, Map<Term, List<Function>> C_map, 
                               Map<Term, List<Term>> C_scope, Substitution assignment) {
    ConstraintChecker checker = new ConstraintChecker(C_map, C_scope, variable, assignment, verbose, loggerName);
    return checker.checkAllConstraints();
}

private static class VariableContext {
    final List<Term> remainingVariables;
    final Substitution assignment;
    final Term variable;
    Substitution nextAssignment;
    
    VariableContext(List<Term> variables, Substitution currentAssignment) {
        this.remainingVariables = new ArrayList<>(variables);
        this.assignment = currentAssignment;
        this.variable = remainingVariables.remove(0);
    }
    
    void createNextAssignment(Term value) {
        nextAssignment = assignment.copy();
        nextAssignment.add(variable, value);
        
        if (verbose >= 1) Logger.incDepth();
    }
    
    void restoreVariable() {
        remainingVariables.add(0, variable);
    }
}

private static class ConstraintChecker {
    private final List<Function> constraints;
    private final List<Term> constraintScopes;
    private final Substitution assignment;
    private final int verbose;
    private final String loggerName;
    
    ConstraintChecker(Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, 
                     Term variable, Substitution assignment, int verbose, String loggerName) {
        this.constraints = C_map.getOrDefault(variable, EmptyList);
        this.constraintScopes = C_scope.getOrDefault(variable, EmptyTermList);
        this.assignment = assignment;
        this.verbose = verbose;
        this.loggerName = loggerName;
    }
    
    boolean checkAllConstraints() {
        for (int i = 0; i < constraints.size(); i++) {
            if (!checkSingleConstraint(constraints.get(i), constraintScopes.get(i))) {
                if (verbose >= 1) Logger.decDepth();
                return false;
            }
        }
        
        if (verbose >= 1) Logger.decDepth();
        return true;
    }
    
    private boolean checkSingleConstraint(Function constraintFunction, Term scope) {
        Term args = scope.substitute(assignment);
        Term result = constraintFunction.apply(args);
        
        if (verbose >= 1) {
            Logger.msg(loggerName, "Constraint: " + constraintFunction);
            Logger.msg(loggerName, "Result: " + result);
        }
        
        return result.getBooleanValue();
    }
}