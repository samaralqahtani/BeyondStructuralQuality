private boolean check(Term type, Term t) {
    if (type instanceof TupleTerm) {
        return checkTupleType(type, t);
    } else if (type instanceof SymbolicTerm) {
        return evaluateSymbolicType(type, t);
    } else if (type instanceof FunctionReferenceTerm) {
        return evaluateFunctionReferenceType(type, t);
    } else {
        throw new IllegalArgumentException("#type definition must be tuple, symbolic, or function reference. Found " + type.getClass().getSimpleName() + ": " + type);
    }
}

private boolean checkTupleType(Term type, Term t) {
    Term typeClass = type.get(0);

    switch (typeClass.toString()) {
        case "basic-type":
            return evaluateBasicType(type, t);
        case "org.aiddl.type.set-of":
        case "org.aiddl.type.list-of":
        case "org.aiddl.type.collection-of":
            return checkCollectionType(type, t, typeClass);
        case "org.aiddl.type.tuple.signed":
            return checkSignedTupleType(type, t);
        case "org.aiddl.type.dictionary":
            return checkDictionaryType(type, t);
        case "org.aiddl.type.matrix":
            return checkMatrixType(type, t);
        case "org.aiddl.type.enum":
            return checkEnumType(type, t);
        case "org.aiddl.type.range":
            return checkRangeType(type, t);
        case "org.aiddl.type.typed-key-value":
            return checkTypedKeyValueType(type, t);
        case "org.aiddl.type.union":
            return checkUnionType(type, t);
        case "org.aiddl.type.intersection":
            return checkIntersectionType(type, t);
        default:
            throw new IllegalArgumentException("#type expression not supported: " + type);
    }
}

private boolean evaluateBasicType(Term type, Term t) {
    Term e = Term.tuple(Term.tuple(type.get(1), t));
    return this.eval.apply(e).getBooleanValue();
}

private boolean checkCollectionType(Term type, Term t, Term typeClass) {
    Term subType = type.get(1);
    if (isMatchingCollectionType(t, typeClass)) {
        Logger.incDepth();
        for (Term e : t.asSet()) {
            if (!this.check(subType, e)) {
                Logger.decDepth();
                return false;
            }
        }
        Logger.decDepth();
        return true;
    }
    return false;
}

private boolean isMatchingCollectionType(Term t, Term typeClass) {
    if (typeClass.equals(Term.sym("org.aiddl.type.set-of"))) {
        return t instanceof SetTerm;
    } else if (typeClass.equals(Term.sym("org.aiddl.type.list-of"))) {
        return t instanceof ListTerm;
    } else if (typeClass.equals(Term.sym("org.aiddl.type.collection-of"))) {
        return t instanceof CollectionTerm;
    }
    return false;
}

private boolean checkSignedTupleType(Term type, Term t) {
    if (!(t instanceof TupleTerm)) return false;

    Term signature = type.get(1);
    NumericalTerm min = type.getOrDefault(Term.sym("min"), Term.integer(signature.size())).asNum();
    NumericalTerm max = type.getOrDefault(Term.sym("max"), Term.integer(signature.size())).asNum();
    NumericalTerm repeat = type.getOrDefault(Term.sym("repeat"), Term.integer(1)).asNum();

    int repeatStartIdx = signature.size() - repeat.getIntValue();
    NumericalTerm tSize = Term.integer(t.size());

    if (tSize.greaterThanEq(min) && tSize.lessThanEq(max)) {
        Logger.incDepth();
        for (int i = 0; i < t.size(); i++) {
            int sigIdx = (i >= signature.size()) ? repeatStartIdx + (i - signature.size()) % repeat.getIntValue() : i;
            if (!this.check(signature.get(sigIdx), t.get(i))) {
                Logger.decDepth();
                return false;
            }
        }
        Logger.decDepth();
        return true;
    }
    return false;
}

private boolean checkDictionaryType(Term type, Term t) {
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

private boolean checkMatrixType(Term type, Term t) {
    if (!(t instanceof TupleTerm || t instanceof ListTerm)) return false;

    Term colTypes = type.get(Term.sym("col-types"));
    Term rowTypes = type.get(Term.sym("row-types"));
    Term cellType = type.get(Term.sym("cell-type"));

    int m = type.getOrDefault(Term.sym("m"), Term.integer(t.size())).asInt().getIntValue();
    int n = (m == 0) ? 0 : type.getOrDefault(Term.sym("n"), Term.integer(t.get(0).size())).asInt().getIntValue();

    if (t.size() != m) return false;

    for (int i = 0; i < m; i++) {
        if (t.get(i).size() != n) return false;
        for (int j = 0; j < n; j++) {
            if (!isMatrixCellValid(cellType, rowTypes, colTypes, t, i, j)) {
                return false;
            }
        }
    }
    return true;
}

private boolean isMatrixCellValid(Term cellType, Term rowTypes, Term colTypes, Term t, int i, int j) {
    boolean cellOkay = (cellType == null) || check(cellType, t.get(i).get(j));
    boolean rowOkay = (rowTypes == null) || check(rowTypes.get(i), t.get(i).get(j));
    boolean colOkay = (colTypes == null) || check(colTypes.get(j), t.get(i).get(j));
    return cellOkay && rowOkay && colOkay;
}

private boolean checkEnumType(Term type, Term t) {
    return type.get(1).asCollection().contains(t);
}

private boolean checkRangeType(Term type, Term t) {
    if (!(t instanceof NumericalTerm)) return false;

    NumericalTerm min = type.getOrDefault(Term.sym("min"), Term.infNeg()).asNum();
    NumericalTerm max = type.getOrDefault(Term.sym("max"), Term.infPos()).asNum();
    return t.asNum().greaterThanEq(min) && t.asNum().lessThanEq(max);
}

private boolean checkTypedKeyValueType(Term type, Term t) {
    if (!(t instanceof KeyValueTerm)) return false;

    return this.check(type.get(1).getKey(), t.getKey()) &&
           this.check(type.get(1).getValue(), t.getValue());
}

private boolean checkUnionType(Term type, Term t) {
    for (Term choice : type.get(1).asCollection()) {
        if (this.check(choice, t)) return true;
    }
    return false;
}

private boolean checkIntersectionType(Term type, Term t) {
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