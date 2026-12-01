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
        for (Term c : arg.asCollection()) {
            if (evaluatable(c)) {
                return true;
            }
        }
        return false;
    }

    if (arg instanceof TupleTerm) {
        if (arg.size() == 0) {
            return false;
        }

        if (fReg.hasFunction(arg.get(0))) {
            return true;
        }

        for (int i = 0; i < arg.size(); i++) {
            if (evaluatable(arg.get(i))) {
                return true;
            }
        }
        return false;
    }

    return false;
}