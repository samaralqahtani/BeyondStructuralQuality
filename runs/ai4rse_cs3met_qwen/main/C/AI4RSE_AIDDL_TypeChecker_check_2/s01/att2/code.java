private boolean check(Term type, Term t) {
    boolean result = checkType(type, t);
    
    if (result && (type instanceof TupleTerm)) {
        result = checkConstraint(type, t);
    }
    
    logTypeErrorIfNeeded(result, type, t);
    return result;
}

private boolean checkType(Term type, Term t) {
    if (type instanceof TupleTerm) {
        return checkTupleType(type.asTuple(), t);
    } else if (type instanceof SymbolicTerm) {
        return checkSymbolicType(type.asSym(), t);
    } else if (type instanceof FunctionReferenceTerm) {
        return checkFunctionReferenceType(type.asFunRef(), t);
    } else {
        throw new IllegalArgumentException("#type definition must be tuple, symbolic, or function reference. Found " 
            + type.getClass().getSimpleName() + ": " + type);
    }
}

private boolean checkTupleType(TupleTerm type, Term t) {
    Term typeClass = type.get(0);
    
    switch (getTypeClassIdentifier(typeClass)) {
        case BASIC_TYPE:
            return checkBasicType(type, t);
        case SET_OF:
            return checkContainerType(t, type.get(1), term -> term instanceof SetTerm);
        case LIST_OF:
            return checkContainerType(t, type.get(1), term -> term instanceof ListTerm);
        case COLLECTION_OF:
            return checkContainerType(t, type.get(1), term -> term instanceof CollectionTerm);
        case TUPLE_SIGNED:
            return checkSignedTupleType(type, t);
        case DICTIONARY:
            return checkDictionaryType(type, t);
        case MATRIX:
            return checkMatrixType(type, t);
        case ENUM:
            return checkEnumType(type, t);
        case RANGE:
            return checkRangeType(type, t);
        case TYPED_KEY_VALUE:
            return checkTypedKeyValue(type, t);
        case UNION:
            return checkUnionType(type, t);
        case INTERSECTION:
            return checkIntersectionType(type, t);
        default:
            throw new IllegalArgumentException("#type expression not supported: " + type);
    }
}

private enum TypeClass {
    BASIC_TYPE,
    SET_OF,
    LIST_OF,
    COLLECTION_OF,
    TUPLE_SIGNED,
    DICTIONARY,
    MATRIX,
    ENUM,
    RANGE,
    TYPED_KEY_VALUE,
    UNION,
    INTERSECTION,
    UNKNOWN
}

private TypeClass getTypeClassIdentifier(Term typeClass) {
    if (typeClass.equals(Term.sym("basic-type"))) return TypeClass.BASIC_TYPE;
    if (typeClass.equals(Term.sym("org.aiddl.type.set-of"))) return TypeClass.SET_OF;
    if (typeClass.equals(Term.sym("org.aiddl.type.list-of"))) return TypeClass.LIST_OF;
    if (typeClass.equals(Term.sym("org.aiddl.type.collection-of"))) return TypeClass.COLLECTION_OF;
    if (typeClass.equals(Term.sym("org.aiddl.type.tuple.signed"))) return TypeClass.TUPLE_SIGNED;
    if (typeClass.equals(Term.sym("org.aiddl.type.dictionary"))) return TypeClass.DICTIONARY;
    if (typeClass.equals(Term.sym("org.aiddl.type.matrix"))) return TypeClass.MATRIX;
    if (typeClass.equals(Term.sym("org.aiddl.type.enum"))) return TypeClass.ENUM;
    if (typeClass.equals(Term.sym("org.aiddl.type.range"))) return TypeClass.RANGE;
    if (typeClass.equals(Term.sym("org.aiddl.type.typed-key-value"))) return TypeClass.TYPED_KEY_VALUE;
    if (typeClass.equals(Term.sym("org.aiddl.type.union"))) return TypeClass.UNION;
    if (typeClass.equals(Term.sym("org.aiddl.type.intersection"))) return TypeClass.INTERSECTION;
    return TypeClass.UNKNOWN;
}

private boolean checkBasicType(TupleTerm type, Term t) {
    Term e = Term.tuple(Term.tuple(type.get(1), t));
    return this.eval.apply(e).getBooleanValue();
}

@FunctionalInterface
private interface TypePredicate {
    boolean test(Term term);
}

private boolean checkContainerType(Term t, Term subType, TypePredicate predicate) {
    if (!predicate.test(t)) {
        return false;
    }
    
    Logger.incDepth();
    try {
        for (Term e : t.asSet()) {
            if (!this.check(subType, e)) {
                return false;
            }
        }
        return true;
    } finally {
        Logger.decDepth();
    }
}

private boolean checkSignedTupleType(TupleTerm type, Term t) {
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
    try {
        for (int i = 0; i < t.size(); i++) {
            int sigIdx = i;
            if (i >= signature.size()) {
                sigIdx = repeatStartIdx + (i - signature.size()) % repeat.getIntValue();
            }
            if (!this.check(signature.get(sigIdx), t.get(i))) {
                return false;
            }
        }
        return true;
    } finally {
        Logger.decDepth();
    }
}

private boolean checkDictionaryType(TupleTerm type, Term t) {
    CollectionTerm keyTypeCol = type.get(1).asCollection();
    
    Logger.incDepth();
    try {
        for (Term kvp : keyTypeCol) {
            Term e = t.get(kvp.getKey());
            if (e == null || !this.check(kvp.getValue(), e)) {
                return false;
            }
        }

        CollectionTerm optional = type.getOrDefault(Term.sym("optional"), Term.set()).asCollection();
        for (Term kvp : optional) {
            Term e = t.get(kvp.getKey());
            if (e != null && !this.check(kvp.getValue(), e)) {
                return false;
            }
        }
        return true;
    } finally {
        Logger.decDepth();
    }
}

private boolean checkMatrixType(TupleTerm type, Term t) {
    if (!((t instanceof TupleTerm) || (t instanceof ListTerm))) {
        return false;
    }
    
    Term colTypes = type.get(Term.sym("col-types"));
    Term rowTypes = type.get(Term.sym("row-types"));
    Term cellType = type.get(Term.sym("cell-type"));

    int m = type.getOrDefault(Term.sym("m"), Term.integer(t.size())).asInt().getIntValue();
    int n = m == 0 ? 0 : type.getOrDefault(Term.sym("n"), Term.integer(t.get(0).size())).asInt().getIntValue();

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

private boolean checkEnumType(TupleTerm type, Term t) {
    return type.get(1).asCollection().contains(t);
}

private boolean checkRangeType(TupleTerm type, Term t) {
    if (!(t instanceof NumericalTerm)) {
        return false;
    }
    
    NumericalTerm min = type.getOrDefault(Term.sym("min"), Term.infNeg()).asNum();
    NumericalTerm max = type.getOrDefault(Term.sym("max"), Term.infPos()).asNum();
    
    return t.asNum().greaterThanEq(min) && t.asNum().lessThanEq(max);
}

private boolean checkTypedKeyValue(TupleTerm type, Term t) {
    if (!(t instanceof KeyValueTerm)) {
        return false;
    }
    
    return this.check(type.get(1).getKey(), t.getKey()) 
        && this.check(type.get(1).getValue(), t.getValue());
}

private boolean checkUnionType(TupleTerm type, Term t) {
    for (Term choice : type.get(1).asCollection()) {
        if (this.check(choice, t)) {
            return true;
        }
    }
    return false;
}

private boolean checkIntersectionType(TupleTerm type, Term t) {
    for (Term choice : type.get(1).asCollection()) {
        if (!this.check(choice, t)) {
            return false;
        }
    }
    return true;
}

private boolean checkSymbolicType(SymbolicTerm type, Term t) {
    Term e = Term.tuple(type, t);
    return this.eval.apply(e).getBooleanValue();
}

private boolean checkFunctionReferenceType(FunctionReferenceTerm type, Term t) {
    return type.getFunctionOrPanic().apply(t).getBooleanValue();
}

private boolean checkConstraint(Term type, Term t) {
    Term constraint = type.get(Term.sym("constraint"));
    if (constraint != null && constraint instanceof FunctionReferenceTerm) {
        boolean result = constraint.asFunRef().getFunction().apply(t).getBooleanValue();
        logConstraintViolationIfNeeded(result, t, constraint);
        return result;
    }
    return true;
}

private void logConstraintViolationIfNeeded(boolean result, Term t, Term constraint) {
    if (!result && eval.getVerbosity() >= 1) {
        Logger.incDepth();
        Logger.msg("TypeCheck", t + " does not satisfy " + constraint);
        Logger.decDepth();
    }
}

private void logTypeErrorIfNeeded(boolean result, Term type, Term t) {
    if (!result && eval.getVerbosity() >= 1) {
        Logger.msg("TypeCheck", t + " !! " + type);
    }
}