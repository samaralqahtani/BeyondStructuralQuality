final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parsePrimaryTerm(db, freg);
    term = parseAssociations(term, db, freg);
    logTermIfVerbose(term);
    return term;
}

private Term parsePrimaryTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }

    int tokenKind = getNextTokenKind();
    if (isSimpleTerm(tokenKind)) {
        return parseSimpleTerm(tokenKind, db, freg);
    } else if (isComplexTerm(tokenKind)) {
        return parseComplexTerm(db, freg);
    } else {
        throwUnexpectedTokenException();
        return null; // Unreachable, but required for compilation
    }
}

private boolean isSimpleTerm(int tokenKind) {
    return tokenKind == RATIONAL || tokenKind == SCIREAL || tokenKind == REAL || tokenKind == INF ||
           tokenKind == NAN || tokenKind == VARIABLE || tokenKind == STRING || tokenKind == SYMBOL ||
           tokenKind == SREF || tokenKind == FREF;
}

private Term parseSimpleTerm(int tokenKind, Container db, FunctionRegistry freg) throws ParseException {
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

    int tokenKind = getNextTokenKind();
    switch (tokenKind) {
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

private Term parseAssociations(Term term, Container db, FunctionRegistry freg) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }

    if (jj_2_4(2)) {
        return parseKeyValueAssociation(term, db, freg);
    }

    if (getNextTokenKind() == REF) {
        return parseReferenceAssociation(term, db, freg);
    }

    throwUnexpectedTokenException();
    return term; // Unreachable, but required for compilation
}

private Term parseKeyValueAssociation(Term term, Container db, FunctionRegistry freg) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceAssociation(Term term, Container db, FunctionRegistry freg) throws ParseException {
    jj_consume_token(REF);
    Term value = parseReferenceValue();
    Term resolvedModName = db.resolveModuleAlias(Parser.getCurrentModule(), value);

    term = (resolvedModName != null) ? Term.ref(term, value, resolvedModName) : Term.ref(term, value);

    if (jj_2_3(2)) {
        term = parseKeyValueAssociation(term, db, freg);
    }

    return term;
}

private Term parseReferenceValue() throws ParseException {
    int tokenKind = getNextTokenKind();
    switch (tokenKind) {
        case SYMBOL:
            return SymbolicTerm();
        case VARIABLE:
            return VariableTerm();
        default:
            throwUnexpectedTokenException();
            return null; // Unreachable, but required for compilation
    }
}

private int getNextTokenKind() throws ParseException {
    return (jj_ntk == -1) ? jj_ntk() : jj_ntk;
}

private void throwUnexpectedTokenException() throws ParseException {
    jj_consume_token(-1);
    throw new ParseException();
}

private void logTermIfVerbose(Term term) {
    if (verbose) {
        System.out.println(term);
    }
}