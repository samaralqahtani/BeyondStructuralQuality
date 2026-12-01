private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map,
                          Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleEmptyVariableList(a);
    }

    Term variable = X.remove(0);
    logVariableStart(a, variable);

    Substitution result = tryAllValues(variable, X, D, C_map, C_scope, a);

    X.add(0, variable);
    logVariableEnd();

    return result;
}

private Substitution handleEmptyVariableList(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "solution=" + a);
    }
    return a;
}

private void logVariableStart(Substitution a, Term variable) {
    if (verbose >= 1) {
        Logger.msg(loggerName, "a=" + a);
        Logger.msg(loggerName, "x=" + variable);
        Logger.incDepth();
    }
}

private void logVariableEnd() {
    if (verbose >= 1) {
        Logger.decDepth();
    }
}

private Substitution tryAllValues(Term variable, List<Term> remainingVariables, Map<Term, List<Term>> domains,
                                 Map<Term, List<Function>> constraintMap, Map<Term, List<Term>> constraintScopes,
                                 Substitution currentAssignment) {
    for (Term value : domains.get(variable)) {
        if (verbose >= 1) {
            Logger.msg(loggerName, "v=" + value);
        }

        Substitution extendedAssignment = extendAssignment(currentAssignment, variable, value);

        if (checkConstraintsForVariable(variable, constraintMap, constraintScopes, extendedAssignment)) {
            Substitution solution = solve(remainingVariables, domains, constraintMap, constraintScopes, extendedAssignment);
            if (solution != null) {
                return solution;
            }
        }
    }
    return null;
}

private Substitution extendAssignment(Substitution assignment, Term variable, Term value) {
    Substitution extended = assignment.copy();
    extended.add(variable, value);
    if (verbose >= 1) {
        Logger.incDepth();
    }
    return extended;
}

private boolean checkConstraintsForVariable(Term variable, Map<Term, List<Function>> constraintMap,
                                          Map<Term, List<Term>> constraintScopes, Substitution assignment) {
    List<Function> constraints = constraintMap.getOrDefault(variable, EmptyList);
    List<Term> scopes = constraintScopes.getOrDefault(variable, EmptyTermList);

    boolean satisfied = evaluateConstraints(constraints, scopes, assignment);

    if (verbose >= 1) {
        Logger.decDepth();
    }

    return satisfied;
}

private boolean evaluateConstraints(List<Function> constraints, List<Term> scopes, Substitution assignment) {
    for (int i = 0; i < constraints.size(); i++) {
        Term args = scopes.get(i).substitute(assignment);
        Term result = constraints.get(i).apply(args);

        if (verbose >= 1) {
            Logger.msg(loggerName, "Constraint: " + constraints.get(i));
            Logger.msg(loggerName, "Result: " + result);
        }

        if (!result.getBooleanValue()) {
            return false;
        }
    }
    return true;
}