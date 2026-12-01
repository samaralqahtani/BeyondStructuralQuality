private boolean check(Term type, Term t) {
    boolean result = checkType(type, t);
    
    if (result && (type instanceof TupleTerm)) {
        result = checkConstraint((TupleTerm) type, t);
    }
    
    if (!result) {
        logTypeError(t, type);
    }
    
    return result;
}

private boolean checkType(Term type, Term t) {
    if (type instanceof TupleTerm) {
        return checkTupleType((TupleTerm) type, t);
    } else if (type instanceof SymbolicTerm) {
        return checkSymbolicType((SymbolicTerm) type, t);
    } else if (type instanceof FunctionReferenceTerm) {
        return checkFunctionReferenceType((FunctionReferenceTerm) type, t);
    } else {
        throw new IllegalArgumentException(
            "#type definition must be tuple, symbolic, or function reference. Found " 
            + type.getClass().getSimpleName() + ": " + type);
    }
}

private boolean checkTupleType(TupleTerm type, Term t) {
    Term typeClass = type.get(0);
    
    if (typeClass.equals(Term.sym("basic-type"))) {
        return checkBasicType(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.set-of"))) {
        return checkSetOfType(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.list-of"))) {
        return checkListOfType(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.collection-of"))) {
        return checkCollectionOfType(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.tuple.signed"))) {
        return checkSignedTupleType(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.dictionary"))) {
        return checkDictionaryType(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.matrix"))) {
        return checkMatrixType(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.enum"))) {
        return checkEnumType(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.range"))) {
        return checkRangeType(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.typed-key-value"))) {
        return checkTypedKeyValue(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.union"))) {
        return checkUnionType(type, t);
    } else if (typeClass.equals(Term.sym("org.aiddl.type.intersection"))) {
        return checkIntersectionType(type, t);
    } else {
        throw new IllegalArgumentException("#type expression not supported: " + type);
    }
}

private boolean checkBasicType(TupleTerm type, Term t) {
    Term e = Term.tuple(Term.tuple(type.get(1), t));
    return this.eval.apply(e).getBooleanValue();
}

private boolean checkSetOfType(TupleTerm type, Term t) {
    Term subType = type.get(1);
    if (!(t instanceof SetTerm)) {
        return false;
    }
    
    return checkCollectionElements(subType, t.asSet());
}

private boolean checkListOfType(TupleTerm type, Term t) {
    Term subType = type.get(1);
    if (!(t instanceof ListTerm)) {
        return false;
    }
    
    return checkCollectionElements(subType, t.asSet());
}

private boolean checkCollectionOfType(TupleTerm type, Term t) {
    Term subType = type.get(1);
    if (!(t instanceof CollectionTerm)) {
        return false;
    }
    
    return checkCollectionElements(subType, t.asSet());
}

private boolean checkCollectionElements(Term subType, SetTerm elements) {
    Logger.incDepth();
    try {
        for (Term element : elements) {
            if (!this.check(subType, element)) {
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
        // Check required keys
        for (Term kvp : keyTypeCol) {
            Term value = t.get(kvp.getKey());
            if (value == null || !this.check(kvp.getValue(), value)) {
                return false;
            }
        }
        
        // Check optional keys
        CollectionTerm optional = type.getOrDefault(Term.sym("optional"), Term.set()).asCollection();
        for (Term kvp : optional) {
            Term value = t.get(kvp.getKey());
            if (value != null && !this.check(kvp.getValue(), value)) {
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

private boolean checkConstraint(TupleTerm type, Term t) {
    Term constraint = type.get(Term.sym("constraint"));
    if (constraint != null && constraint instanceof FunctionReferenceTerm) {
        boolean result = constraint.asFunRef().getFunction().apply(t).getBooleanValue();
        if (!result && eval.getVerbosity() >= 1) {
            Logger.incDepth();
            Logger.msg("TypeCheck", t + " does not satisfy " + constraint);
            Logger.decDepth();
        }
        return result;
    }
    return true;
}

private void logTypeError(Term t, Term type) {
    if (eval.getVerbosity() >= 1) {
        Logger.msg("TypeCheck", t + " !! " + type);
    }
}