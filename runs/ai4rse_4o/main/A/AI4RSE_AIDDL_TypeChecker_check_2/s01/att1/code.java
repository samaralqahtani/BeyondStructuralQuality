private boolean check(Term type, Term t) {
    if (type instanceof TupleTerm) {
        return checkTupleType(type, t);
    } else if (type instanceof SymbolicTerm) {
        return evaluateType(type, t);
    } else if (type instanceof FunctionReferenceTerm) {
        return type.asFunRef().getFunctionOrPanic().apply(t).getBooleanValue();
    } else {
        throw new IllegalArgumentException("#type definition must be tuple, symbolic, or function reference. Found " + type.getClass().getSimpleName() + ": " + type);
    }
}

private boolean checkTupleType(Term type, Term t) {
    Term typeClass = type.get(0);

    if (typeClass.equals(Term.sym("basic-type"))) {
        return evaluateBasicType(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.set-of"))) {
        return checkCollectionType(type, t, SetTerm.class);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.list-of"))) {
        return checkCollectionType(type, t, ListTerm.class);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.collection-of"))) {
        return checkCollectionType(type, t, CollectionTerm.class);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.tuple.signed"))) {
        return checkSignedTuple(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.dictionary"))) {
        return checkDictionary(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.matrix"))) {
        return checkMatrix(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.enum"))) {
        return type.get(1).asCollection().contains(t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.range"))) {
        return checkRange(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.typed-key-value"))) {
        return checkKeyValue(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.union"))) {
        return checkUnion(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.intersection"))) {
        return checkIntersection(type, t);
    } else {
        throw new IllegalArgumentException("#type expression not supported: " + type);
    }
}

private boolean evaluateBasicType(Term type, Term t) {
    Term e = Term.tuple(Term.tuple(type.get(1), t));
    return this.eval.apply(e).getBooleanValue();
}

private boolean checkCollectionType(Term type, Term t, Class<?> collectionClass) {
    if (!collectionClass.isInstance(t)) {
        return false;
    }

    Term subType = type.get(1);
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

private boolean checkSignedTuple(Term type, Term t) {
    if (!(t instanceof TupleTerm)) {
        return false;
    }

    Term signature = type.get(1);
    NumericalTerm min = type.getOrDefault(Term.sym("min"), Term.integer(signature.size())).asNum();
    NumericalTerm max = type.getOrDefault(Term.sym("max"), Term.integer(signature.size())).asNum();
    NumericalTerm repeat = type.getOrDefault(Term.sym("repeat"), Term.integer(1)).asNum();

    int repeatStartIdx = signature.size() - repeat.getIntValue();
    NumericalTerm tSize = Term.integer(t.size());

    if (!tSize.greaterThanEq(min) || !tSize.lessThanEq(max)) {
        return false;
    }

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

private boolean checkDictionary(Term type, Term t) {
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

private boolean checkMatrix(Term type, Term t) {
    if (!(t instanceof TupleTerm || t instanceof ListTerm)) {
        return false;
    }

    Term colTypes = type.get(Term.sym("col-types"));
    Term rowTypes = type.get(Term.sym("row-types"));
    Term cellType = type.get(Term.sym("cell-type"));

    int m = type.getOrDefault(Term.sym("m"), Term.integer(t.size())).asInt().getIntValue();
    int n = (m == 0) ? 0 : type.getOrDefault(Term.sym("n"), Term.integer(t.get(0).size())).asInt().getIntValue();

    if (t.size() != m) {
        return false;
    }

    for (int i = 0; i < m; i++) {
        if (t.get(i).size() != n) {
            return false;
        }
        for (int j = 0; j < n; j++) {
            boolean cellOkay = (cellType == null) || check(cellType, t.get(i).get(j));
            boolean rowOkay = (rowTypes == null) || check(rowTypes.get(i), t.get(i).get(j));
            boolean colOkay = (colTypes == null) || check(colTypes.get(j), t.get(i).get(j));
            if (!(cellOkay && rowOkay && colOkay)) {
                return false;
            }
        }
    }
    return true;
}

private boolean checkRange(Term type, Term t) {
    if (!(t instanceof NumericalTerm)) {
        return false;
    }

    NumericalTerm min = type.getOrDefault(Term.sym("min"), Term.infNeg()).asNum();
    NumericalTerm max = type.getOrDefault(Term.sym("max"), Term.infPos()).asNum();
    return t.asNum().greaterThanEq(min) && t.asNum().lessThanEq(max);
}

private boolean checkKeyValue(Term type, Term t) {
    if (!(t instanceof KeyValueTerm)) {
        return false;
    }
    return this.check(type.get(1).getKey(), t.getKey()) && this.check(type.get(1).getValue(), t.getValue());
}

private boolean checkUnion(Term type, Term t) {
    for (Term choice : type.get(1).asCollection()) {
        if (this.check(choice, t)) {
            return true;
        }
    }
    return false;
}

private boolean checkIntersection(Term type, Term t) {
    for (Term choice : type.get(1).asCollection()) {
        if (!this.check(choice, t)) {
            return false;
        }
    }
    return true;
}

private boolean evaluateType(Term type, Term t) {
    Term e = Term.tuple(type, t);
    return this.eval.apply(e).getBooleanValue();
}