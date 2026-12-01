private Substitution solve(List<Term> X, Map<Term, List<Term>> D, Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, Substitution a) {
    if (X.isEmpty()) {
        return handleEmptyX(a);
    }

    Term x = X.remove(0);
    logVariableInfo(a, x);

    Substitution result = tryValuesForVariable(x, X, D, C_map, C_scope, a);
    
    X.add(0, x);
    decreaseLogDepthIfVerbose();
    return result;
}

private Substitution handleEmptyX(Substitution a) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "solution=" + a);
    }
    return a;
}

private void logVariableInfo(Substitution a, Term x) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "a=" + a);
        Logger.msg(this.loggerName, "x=" + x);
        Logger.incDepth();
    }
}

private Substitution tryValuesForVariable(Term x, List<Term> X, Map<Term, List<Term>> D, 
                                         Map<Term, List<Function>> C_map, Map<Term, List<Term>> C_scope, 
                                         Substitution a) {
    for (Term v : D.get(x)) {
        if (verbose >= 1) Logger.msg(this.loggerName, "v=" + v);
        
        Substitution aNext = a.copy().add(x, v);
        
        if (checkConstraints(x, C_map, C_scope, aNext)) {
            Substitution solution = solve(X, D, C_map, C_scope, aNext);
            if (solution != null) {
                decreaseLogDepthIfVerbose();
                return solution;
            }
        }
    }
    return null;
}

private boolean checkConstraints(Term x, Map<Term, List<Function>> C_map, 
                                Map<Term, List<Term>> C_scope, Substitution aNext) {
    increaseLogDepthIfVerbose();
    
    List<Function> constraints = C_map.getOrDefault(x, EmptyList);
    List<Term> constraintScopes = C_scope.getOrDefault(x, EmptyTermList);
    
    boolean allSatisfied = evaluateConstraints(constraints, constraintScopes, aNext);
    
    decreaseLogDepthIfVerbose();
    return allSatisfied;
}

private boolean evaluateConstraints(List<Function> constraints, List<Term> constraintScopes, Substitution aNext) {
    for (int i = 0; i < constraints.size(); i++) {
        Function constraintFunction = constraints.get(i);
        Term arguments = constraintScopes.get(i).substitute(aNext);
        Term result = constraintFunction.apply(arguments);
        
        logConstraintResult(constraintFunction, result);
        
        if (!result.getBooleanValue()) {
            return false;
        }
    }
    return true;
}

private void logConstraintResult(Function constraintFunction, Term result) {
    if (verbose >= 1) {
        Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
        Logger.msg(this.loggerName, "Result: " + result);
    }
}

private void increaseLogDepthIfVerbose() {
    if (verbose >= 1) Logger.incDepth();
}

private void decreaseLogDepthIfVerbose() {
    if (verbose >= 1) Logger.decDepth();
}