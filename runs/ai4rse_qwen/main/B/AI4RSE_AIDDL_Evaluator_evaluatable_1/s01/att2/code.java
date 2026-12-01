private boolean evaluatable(Term arg) {
    // Handle simple terminal types that are never evaluatable
    if (arg instanceof SymbolicTerm || 
        arg instanceof NumericalTerm || 
        arg instanceof VariableTerm || 
        arg instanceof StringTerm) {
        return false;
    }
    
    // Handle reference types
    if (arg instanceof ReferenceTerm) {
        return true;
    }
    
    if (arg instanceof FunctionReferenceTerm) {
        return false;
    }
    
    // Handle composite types recursively
    return evaluatableComposite(arg);
}

private boolean evaluatableComposite(Term arg) {
    if (arg instanceof KeyValueTerm) {
        return evaluatable(arg.getKey()) || evaluatable(arg.getValue());
    }
    
    if (arg instanceof CollectionTerm) {
        return evaluatableCollection(arg.asCollection());
    }
    
    if (arg instanceof TupleTerm) {
        return evaluatableTuple((TupleTerm) arg);
    }
    
    return false;
}

private boolean evaluatableCollection(CollectionTerm collection) {
    for (Term c : collection) {
        if (evaluatable(c)) {
            return true;
        }
    }
    return false;
}

private boolean evaluatableTuple(TupleTerm tuple) {
    if (tuple.size() == 0) {
        return false;
    }
    
    // If first element is a function, the tuple is evaluatable
    if (fReg.hasFunction(tuple.get(0))) {
        return true;
    }
    
    // Check if any element is evaluatable
    for (int i = 0; i < tuple.size(); i++) {
        if (evaluatable(tuple.get(i))) {
            return true;
        }
    }
    
    return false;
}