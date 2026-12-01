private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleBaseCase(a);
    }

    Term variable = X.remove(0);
    logVariableDetails(a, variable);

    Substitution result = tryValuesForVariable(X, D, C_map, C_scope, a, variable);
    
    X.add(0, variable);
    logDepthDecrease();
    return result;
}

private Substitution handleBaseCase(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "solution=" + a);
    }
    return a;
}

private void logVariableDetails(Substitution a, Term variable) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "a=" + a);
        Logger.msg(loggerName, "x=" + variable);
        Logger.incDepth();
    }
}

private Substitution tryValuesForVariable(List<Term> X, Map<Term, List<Term>> D, 
                                         Map<Term, List<Function>> C_map, 
                                         Map<Term, List<Term>> C_scope, 
                                         Substitution a, Term variable) {
    for (Term value : D.get(variable)) {
        if (verbose >= 1) {
            Logger.msg(loggerName, "v=" + value);
        }

        Substitution extendedAssignment = a.copy().add(variable, value);
        
        if (checkConstraintsForVariable(variable, C_map, C_scope, extendedAssignment)) {
            Substitution solution = solve(X, D, C_map, C_scope, extendedAssignment);
            if (solution != null) {
                return solution;
            }
        }
    }
    return null;
}

private boolean checkConstraintsForVariable(Term variable, Map<Term, List<Function>> C_map,
                                          Map<Term, List<Term>> C_scope, Substitution assignment) {
    List<Function> constraints = C_map.getOrDefault(variable, EmptyList);
    List<Term> constraintScopes = C_scope.getOrDefault(variable, EmptyTermList);

    if (constraints.isEmpty()) {
        if (verbose >= 1) Logger.decDepth();
        return true;
    }

    return evaluateAllConstraints(constraints, constraintScopes, assignment);
}

private boolean evaluateAllConstraints(List<Function> constraints, List<Term> constraintScopes, 
                                     Substitution assignment) {
    for (int i = 0; i < constraints.size(); i++) {
        if (!evaluateSingleConstraint(constraints.get(i), constraintScopes.get(i), assignment, i == constraints.size() - 1)) {
            return false;
        }
    }
    return true;
}

private boolean evaluateSingleConstraint(Function constraintFunction, Term scope, 
                                       Substitution assignment, boolean isLast) {
    Term arguments = scope.substitute(assignment);
    Term result = constraintFunction.apply(arguments);

    if (verbose >= 1) {
        Logger.msg(loggerName, "Constraint: " + constraintFunction);
        Logger.msg(loggerName, "Result: " + result);
    }

    boolean satisfied = result.getBooleanValue();
    if (!satisfied && verbose >= 1) {
        Logger.decDepth();
    }
    
    return satisfied;
}

private void logDepthDecrease() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}