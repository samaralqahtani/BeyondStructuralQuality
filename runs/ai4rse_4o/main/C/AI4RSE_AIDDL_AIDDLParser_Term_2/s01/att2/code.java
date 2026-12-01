final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parsePrimaryTerm(db, freg);
    term = parseAssociations(db, freg, term);
    logTerm(term);
    return term;
}

private Term parsePrimaryTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }

    int tokenKind = getNextTokenKind();
    if (isBasicTerm(tokenKind)) {
        return parseBasicTerm(tokenKind, db, freg);
    } else if (isComplexTerm(tokenKind)) {
        return parseComplexTerm(db, freg);
    } else {
        throwUnexpectedTokenException();
        return null; // Unreachable, but required for compilation
    }
}

private boolean isBasicTerm(int tokenKind) {
    return tokenKind == RATIONAL || tokenKind == SCIREAL || tokenKind == REAL || tokenKind == INF ||
           tokenKind == NAN || tokenKind == VARIABLE || tokenKind == STRING || tokenKind == SYMBOL ||
           tokenKind == SREF || tokenKind == FREF;
}

private Term parseBasicTerm(int tokenKind, Container db, FunctionRegistry freg) throws ParseException {
    switch (tokenKind) {
        case RATIONAL:
            return RationalTerm();
        case SCIREAL:
        case REAL:
            return RealTerm();
        case INF:
            return InfTerm();
        case NAN:
            return NanTerm();
        case VARIABLE:
            return VariableTerm();
        case STRING:
            return StringTerm();
        case SYMBOL:
            return SymbolicTerm();
        case SREF:
            return SelfReferenceTerm(db, freg);
        case FREF:
            return FunctionReferenceTerm(db, freg);
        default:
            throwUnexpectedTokenException();
            return null; // Unreachable, but required for compilation
    }
}

private boolean isComplexTerm(int tokenKind) {
    return tokenKind == OTUPLE || tokenKind == OLIST || tokenKind == OSET || tokenKind == ANY;
}

private Term parseComplexTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }

    switch (getNextTokenKind()) {
        case OLIST:
            return ListTerm(db, freg);
        case OSET:
            return SetTerm(db, freg);
        case ANY:
            return AnonymousVariableTerm();
        default:
            throwUnexpectedTokenException();
            return null; // Unreachable, but required for compilation
    }
}

private Term parseAssociations(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }

    if (jj_2_4(2)) {
        return parseKeyValueAssociation(db, freg, term);
    }

    if (getNextTokenKind() == REF) {
        return parseReferenceAssociation(db, freg, term);
    }

    throwUnexpectedTokenException();
    return null; // Unreachable, but required for compilation
}

private Term parseKeyValueAssociation(Container db, FunctionRegistry freg, Term term) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceAssociation(Container db, FunctionRegistry freg, Term term) throws ParseException {
    jj_consume_token(REF);
    Term value = parseReferenceValue();
    Term resolvedModName = db.resolveModuleAlias(Parser.getCurrentModule(), value);

    term = (resolvedModName != null) ? Term.ref(term, value, resolvedModName) : Term.ref(term, value);

    if (jj_2_3(2)) {
        term = parseKeyValueAssociation(db, freg, term);
    }

    return term;
}

private Term parseReferenceValue() throws ParseException {
    int tokenKind = getNextTokenKind();
    if (tokenKind == SYMBOL) {
        return SymbolicTerm();
    } else if (tokenKind == VARIABLE) {
        return VariableTerm();
    } else {
        throwUnexpectedTokenException();
        return null; // Unreachable, but required for compilation
    }
}

private void logTerm(Term term) {
    if (verbose) {
        System.out.println(term);
    }
}

private int getNextTokenKind() {
    return (jj_ntk == -1) ? jj_ntk() : jj_ntk;
}

private void throwUnexpectedTokenException() throws ParseException {
    jj_consume_token(-1);
    throw new ParseException();
}