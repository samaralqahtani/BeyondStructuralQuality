private boolean evaluatable( Term arg ) {
    Boolean answer = evaluatableCache.get(arg);
    if (answer != null) {
        return answer;
    }
    
    answer = computeEvaluatable(arg);
    evaluatableCache.put(arg, answer);
    return answer;
}

private boolean computeEvaluatable(Term arg) {
    if (isSimpleNonEvaluatable(arg)) {
        return false;
    }
    
    if (arg instanceof ReferenceTerm) {
        return true;
    }
    
    if (arg instanceof FunctionReferenceTerm) {
        return false;
    }
    
    if (arg instanceof KeyValueTerm) {
        return evaluatable(arg.getKey()) || evaluatable(arg.getValue());
    }
    
    if (arg instanceof CollectionTerm) {
        return isAnyElementEvaluatable(arg.asCollection());
    }
    
    if (arg instanceof TupleTerm) {
        return isTupleEvaluatable(arg);
    }
    
    return false;
}

private boolean isSimpleNonEvaluatable(Term arg) {
    return arg instanceof SymbolicTerm || 
           arg instanceof NumericalTerm || 
           arg instanceof VariableTerm || 
           arg instanceof StringTerm;
}

private boolean isAnyElementEvaluatable(CollectionTerm collection) {
    for (Term element : collection) {
        if (evaluatable(element)) {
            return true;
        }
    }
    return false;
}

private boolean isTupleEvaluatable(Term tuple) {
    if (tuple.size() == 0) {
        return false;
    }
    
    if (fReg.hasFunction(tuple.get(0))) {
        return true;
    }
    
    return isAnyElementEvaluatable(tuple.asCollection());
}