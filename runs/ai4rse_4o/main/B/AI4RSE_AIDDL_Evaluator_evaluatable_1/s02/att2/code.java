private boolean evaluatable(Term arg) {
    if (isSimpleTerm(arg)) {
        return false;
    }

    if (arg instanceof ReferenceTerm) {
        return true; // evaluatable(this.db.resolveReference(arg.asRef()));
    }

    if (arg instanceof FunctionReferenceTerm) {
        return false; // evaluatable(this.db.resolveReference(arg.asRef()));
    }

    if (arg instanceof KeyValueTerm) {
        return evaluatable(arg.getKey()) || evaluatable(arg.getValue());
    }

    if (arg instanceof CollectionTerm) {
        return isAnyEvaluatable(arg.asCollection());
    }

    if (arg instanceof TupleTerm) {
        return isTupleEvaluatable(arg);
    }

    return false;
}

private boolean isSimpleTerm(Term arg) {
    return arg instanceof SymbolicTerm || arg instanceof NumericalTerm || 
           arg instanceof VariableTerm || arg instanceof StringTerm;
}

private boolean isAnyEvaluatable(CollectionTerm collection) {
    return collection.stream().anyMatch(this::evaluatable);
}

private boolean isTupleEvaluatable(TupleTerm tuple) {
    if (tuple.size() == 0) {
        return false;
    }

    if (fReg.hasFunction(tuple.get(0))) {
        return true;
    }

    return tuple.stream().anyMatch(this::evaluatable);
}