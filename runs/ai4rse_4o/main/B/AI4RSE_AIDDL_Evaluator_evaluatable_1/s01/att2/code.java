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
        return isEvaluatableKeyValue(arg);
    }

    if (arg instanceof CollectionTerm) {
        return isEvaluatableCollection(arg);
    }

    if (arg instanceof TupleTerm) {
        return isEvaluatableTuple(arg);
    }

    return false;
}

private boolean isSimpleTerm(Term arg) {
    return arg instanceof SymbolicTerm || arg instanceof NumericalTerm || 
           arg instanceof VariableTerm || arg instanceof StringTerm;
}

private boolean isEvaluatableKeyValue(Term arg) {
    return evaluatable(arg.getKey()) || evaluatable(arg.getValue());
}

private boolean isEvaluatableCollection(Term arg) {
    return arg.asCollection().stream().anyMatch(this::evaluatable);
}

private boolean isEvaluatableTuple(Term arg) {
    if (arg.size() == 0) {
        return false;
    }

    if (fReg.hasFunction(arg.get(0))) {
        return true;
    }

    return arg.stream().anyMatch(this::evaluatable);
}