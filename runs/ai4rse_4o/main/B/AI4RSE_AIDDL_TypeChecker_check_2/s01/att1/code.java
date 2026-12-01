private boolean check(Term type, Term t) {
    if (type instanceof TupleTerm) {
        return handleTupleType(type, t);
    } else if (type instanceof SymbolicTerm) {
        return evaluateSymbolicType(type, t);
    } else if (type instanceof FunctionReferenceTerm) {
        return evaluateFunctionReferenceType(type, t);
    } else {
        throw new IllegalArgumentException("#type definition must be tuple, symbolic, or function reference. Found " + type.getClass().getSimpleName() + ": " + type);
    }
}

private boolean handleTupleType(Term type, Term t) {
    Term typeClass = type.get(0);

    switch (typeClass.toString()) {
        case "basic-type":
            return evaluateBasicType(type, t);
        case "org.aiddl.type.set-of":
            return evaluateCollectionType(type, t, SetTerm.class);
        case "org.aiddl.type.list-of":
            return evaluateCollectionType(type, t, ListTerm.class);
        case "org.aiddl.type.collection-of":
            return evaluateCollectionType(type, t, CollectionTerm.class);
        case "org.aiddl.type.tuple.signed":
            return evaluateSignedTupleType(type, t);
        case "org.aiddl.type.dictionary":
            return evaluateDictionaryType(type, t);
        case "org.aiddl.type.matrix":
            return evaluateMatrixType(type, t);
        case "org.aiddl.type.enum":
            return type.get(1).asCollection().contains(t);
        case "org.aiddl.type.range":
            return evaluateRangeType(type, t);
        case "org.aiddl.type.typed-key-value":
            return evaluateTypedKeyValueType(type, t);
        case "org.aiddl.type.union":
            return evaluateUnionType(type, t);
        case "org.aiddl.type.intersection":
            return evaluateIntersectionType(type, t);
        default:
            throw new IllegalArgumentException("#type expression not supported: " + type);
    }
}

private boolean evaluateBasicType(Term type, Term t) {
    Term e = Term.tuple(Term.tuple(type.get(1), t));
    return this.eval.apply(e).getBooleanValue();
}

private boolean evaluateCollectionType(Term type, Term t, Class<?> collectionClass) {
    if (!collectionClass.isInstance(t)) return false;

    Term subType = type.get(1);
    Logger.incDepth();
    for (Term e : t.asCollection()) {
        if (!this.check(subType, e)) {
            Logger.decDepth();
            return false;
        }
    }
    Logger.decDepth();
    return true;
}

private boolean evaluateSignedTupleType(Term type, Term t) {
    if (!(t instanceof TupleTerm)) return false;

    Term signature = type.get(1);
    NumericalTerm min = type.getOrDefault(Term.sym("min"), Term.integer(signature.size())).asNum();
    NumericalTerm max = type.getOrDefault(Term.sym("max"), Term.integer(signature.size())).asNum();
    NumericalTerm repeat = type.getOrDefault(Term.sym("repeat"), Term.integer(1)).asNum();

    int repeatStartIdx = signature.size() - repeat.getIntValue();
    NumericalTerm tSize = Term.integer(t.size());

    if (!tSize.greaterThanEq(min) || !tSize.lessThanEq(max)) return false;

    Logger.incDepth();
    for (int i = 0; i < t.size(); i++) {
        int sigIdx = i >= signature.size() ? repeatStartIdx + (i - signature.size()) % repeat.getIntValue() : i;
        if (!this.check(signature.get(sigIdx), t.get(i))) {
            Logger.decDepth();
            return false;
        }
    }
    Logger.decDepth();
    return true;
}

private boolean evaluateDictionaryType(Term type, Term t) {
    CollectionTerm keyTypeCol = type.get(1).asCollection();
    Logger.incDepth();

    for (Term kvp : keyTypeCol) {
        Term e = t.get(kvp.getKey());
        if (e == null || !this.check(kvp.getValue(), e)) {
            Logger.decDepth();
            return false;
        }
    }

    CollectionTerm optional = type.getOrDefault(Term.sym("optional"), Term.set()).asCollection();
    for (Term kvp : optional) {
        Term e = t.get(kvp.getKey());
        if (e != null && !this.check(kvp.getValue(), e)) {
            Logger.decDepth();
            return false;
        }
    }

    Logger.decDepth();
    return true;
}

private boolean evaluateMatrixType(Term type, Term t) {
    if (!(t instanceof TupleTerm || t instanceof ListTerm)) return false;

    Term colTypes = type.get(Term.sym("col-types"));
    Term rowTypes = type.get(Term.sym("row-types"));
    Term cellType = type.get(Term.sym("cell-type"));

    int m = type.getOrDefault(Term.sym("m"), Term.integer(t.size())).asInt().getIntValue();
    int n = m == 0 ? 0 : type.getOrDefault(Term.sym("n"), Term.integer(t.get(0).size())).asInt().getIntValue();

    if (t.size() != m) return false;

    for (int i = 0; i < m; i++) {
        if (t.get(i).size() != n) return false;

        for (int j = 0; j < n; j++) {
            boolean cellOkay = (cellType == null) || check(cellType, t.get(i).get(j));
            boolean rowOkay = (rowTypes == null) || check(rowTypes.get(i), t.get(i).get(j));
            boolean colOkay = (colTypes == null) || check(colTypes.get(j), t.get(i).get(j));
            if (!(cellOkay && rowOkay && colOkay)) return false;
        }
    }
    return true;
}

private boolean evaluateRangeType(Term type, Term t) {
    if (!(t instanceof NumericalTerm)) return false;

    NumericalTerm min = type.getOrDefault(Term.sym("min"), Term.infNeg()).asNum();
    NumericalTerm max = type.getOrDefault(Term.sym("max"), Term.infPos()).asNum();
    return t.asNum().greaterThanEq(min) && t.asNum().lessThanEq(max);
}

private boolean evaluateTypedKeyValueType(Term type, Term t) {
    if (!(t instanceof KeyValueTerm)) return false;

    return this.check(type.get(1).getKey(), t.getKey()) && this.check(type.get(1).getValue(), t.getValue());
}

private boolean evaluateUnionType(Term type, Term t) {
    for (Term choice : type.get(1).asCollection()) {
        if (this.check(choice, t)) return true;
    }
    return false;
}

private boolean evaluateIntersectionType(Term type, Term t) {
    for (Term choice : type.get(1).asCollection()) {
        if (!this.check(choice, t)) return false;
    }
    return true;
}

private boolean evaluateSymbolicType(Term type, Term t) {
    Term e = Term.tuple(type, t);
    return this.eval.apply(e).getBooleanValue();
}

private boolean evaluateFunctionReferenceType(Term type, Term t) {
    return type.asFunRef().getFunctionOrPanic().apply(t).getBooleanValue();
}