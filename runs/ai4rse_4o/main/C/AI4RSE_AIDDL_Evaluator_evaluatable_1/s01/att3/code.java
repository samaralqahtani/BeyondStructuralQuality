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
        return isKeyValueEvaluatable(arg);
    }

    if (arg instanceof CollectionTerm) {
        return isCollectionEvaluatable(arg);
    }

    if (arg instanceof TupleTerm) {
        return isTupleEvaluatable(arg);
    }

    return false;
}

private boolean isSimpleTerm(Term arg) {
    return arg instanceof SymbolicTerm
            || arg instanceof NumericalTerm
            || arg instanceof VariableTerm
            || arg instanceof StringTerm;
}

private boolean isKeyValueEvaluatable(Term arg) {
    return evaluatable(arg.getKey()) || evaluatable(arg.getValue());
}

private boolean isCollectionEvaluatable(Term arg) {
    for (Term c : arg.asCollection()) {
        if (evaluatable(c)) {
            return true;
        }
    }
    return false;
}

private boolean isTupleEvaluatable(Term arg) {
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