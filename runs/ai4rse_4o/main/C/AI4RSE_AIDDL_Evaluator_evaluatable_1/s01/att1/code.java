private boolean evaluatable(Term arg) {
    if (arg instanceof SymbolicTerm || arg instanceof NumericalTerm || arg instanceof VariableTerm || arg instanceof StringTerm) {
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
        return arg.asCollection().stream().anyMatch(this::evaluatable);
    }

    if (arg instanceof TupleTerm) {
        if (arg.size() == 0) {
            return false;
        }

        if (fReg.hasFunction(arg.get(0))) {
            return true;
        }

        return arg.stream().anyMatch(this::evaluatable);
    }

    return false;
}