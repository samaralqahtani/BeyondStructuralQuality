private boolean check( Term type, Term t ) {
    boolean result = checkTypeDefinition(type, t);
    
    if (result && (type instanceof TupleTerm)) {
        result = checkConstraint(type, t);
    }
    
    logTypeCheckResult(result, type, t);
    return result;
}

private boolean checkTypeDefinition(Term type, Term t) {
    if (type instanceof TupleTerm) {
        Term typeClass = type.get(0);
        String typeClassStr = typeClass.toString();
        
        switch (typeClassStr) {
            case "basic-type":
                return checkBasicType(type, t);
            case "org.aiddl.type.set-of":
                return checkSetOfType(type, t);
            case "org.aiddl.type.list-of":
                return checkListOfType(type, t);
            case "org.aiddl.type.collection-of":
                return checkCollectionOfType(type, t);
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
                return checkTypedKeyValue(type, t);
            case "org.aiddl.type.union":
                return checkUnionType(type, t);
            case "org.aiddl.type.intersection":
                return checkIntersectionType(type, t);
            default:
                throw new IllegalArgumentException("#type expression not supported: " + type);
        }
    } else if (type instanceof SymbolicTerm) {
        Term e = Term.tuple(type, t);
        return this.eval.apply(e).getBooleanValue();
    } else if (type instanceof FunctionReferenceTerm) {
        return type.asFunRef().getFunctionOrPanic().apply(t).getBooleanValue();
    } else {
        throw new IllegalArgumentException("#type definition must be tuple, symbolic, or function reference. Found " 
            + type.getClass().getSimpleName() + ": " + type);
    }
}

private boolean checkBasicType(Term type, Term t) {
    Term e = Term.tuple(Term.tuple(type.get(1), t));
    return this.eval.apply(e).getBooleanValue();
}

private boolean checkSetOfType(Term type, Term t) {
    if (!(t instanceof SetTerm)) {
        return false;
    }
    
    Term subType = type.get(1);
    Logger.incDepth();
    try {
        for (Term element : t.asSet()) {
            if (!check(subType, element)) {
                return false;
            }
        }
        return true;
    } finally {
        Logger.decDepth();
    }
}

private boolean checkListOfType(Term type, Term t) {
    if (!(t instanceof ListTerm)) {
        return false;
    }
    
    Term subType = type.get(1);
    Logger.incDepth();
    try {
        for (Term element : t.asSet()) {
            if (!check(subType, element)) {
                return false;
            }
        }
        return true;
    } finally {
        Logger.decDepth();
    }
}

private boolean checkCollectionOfType(Term type, Term t) {
    if (!(t instanceof CollectionTerm)) {
        return false;
    }
    
    Term subType = type.get(1);
    Logger.incDepth();
    try {
        for (Term element : t.asSet()) {
            if (!check(subType, element)) {
                return false;
            }
        }
        return true;
    } finally {
        Logger.decDepth();
    }
}

private boolean checkSignedTupleType(Term type, Term t) {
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
            if (!check(signature.get(sigIdx), t.get(i))) {
                return false;
            }
        }
        return true;
    } finally {
        Logger.decDepth();
    }
}

private boolean checkDictionaryType(Term type, Term t) {
    CollectionTerm keyTypeCol = type.get(1).asCollection();
    Logger.incDepth();
    try {
        for (Term kvp : keyTypeCol) {
            Term value = t.get(kvp.getKey());
            if (value == null || !check(kvp.getValue(), value)) {
                return false;
            }
        }

        CollectionTerm optional = type.getOrDefault(Term.sym("optional"), Term.set()).asCollection();
        for (Term kvp : optional) {
            Term value = t.get(kvp.getKey());
            if (value != null && !check(kvp.getValue(), value)) {
                return false;
            }
        }
        return true;
    } finally {
        Logger.decDepth();
    }
}

private boolean checkMatrixType(Term type, Term t) {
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

private boolean checkEnumType(Term type, Term t) {
    return type.get(1).asCollection().contains(t);
}

private boolean checkRangeType(Term type, Term t) {
    if (!(t instanceof NumericalTerm)) {
        return false;
    }
    
    NumericalTerm min = type.getOrDefault(Term.sym("min"), Term.infNeg()).asNum();
    NumericalTerm max = type.getOrDefault(Term.sym("max"), Term.infPos()).asNum();
    return t.asNum().greaterThanEq(min) && t.asNum().lessThanEq(max);
}

private boolean checkTypedKeyValue(Term type, Term t) {
    if (!(t instanceof KeyValueTerm)) {
        return false;
    }
    
    return check(type.get(1).getKey(), t.getKey()) && check(type.get(1).getValue(), t.getValue());
}

private boolean checkUnionType(Term type, Term t) {
    for (Term choice : type.get(1).asCollection()) {
        if (check(choice, t)) {
            return true;
        }
    }
    return false;
}

private boolean checkIntersectionType(Term type, Term t) {
    for (Term choice : type.get(1).asCollection()) {
        if (!check(choice, t)) {
            return false;
        }
    }
    return true;
}

private boolean checkConstraint(Term type, Term t) {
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

private void logTypeCheckResult(boolean result, Term type, Term t) {
    if (!result && eval.getVerbosity() >= 1) {
        Logger.msg("TypeCheck", t + " !! " + type);
    }
}