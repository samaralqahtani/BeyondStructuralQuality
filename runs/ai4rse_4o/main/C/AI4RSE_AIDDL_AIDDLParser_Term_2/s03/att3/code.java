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
    }

    throwUnexpectedTokenException();
    return null; // Unreachable, but required for compilation
}

private boolean isSimpleTerm(int tokenKind) {
    return switch (tokenKind) {
        case RATIONAL, SCIREAL, REAL, INF, NAN, VARIABLE, STRING, SYMBOL, SREF, FREF -> true;
        default -> false;
    };
}

private Term parseSimpleTerm(int tokenKind, Container db, FunctionRegistry freg) throws ParseException {
    return switch (tokenKind) {
        case RATIONAL -> RationalTerm();
        case SCIREAL, REAL -> RealTerm();
        case INF -> InfTerm();
        case NAN -> NanTerm();
        case VARIABLE -> VariableTerm();
        case STRING -> StringTerm();
        case SYMBOL -> SymbolicTerm();
        case SREF -> SelfReferenceTerm(db, freg);
        case FREF -> FunctionReferenceTerm(db, freg);
        default -> throwUnexpectedTokenException();
    };
}

private boolean isComplexTerm(int tokenKind) {
    return switch (tokenKind) {
        case OTUPLE, OLIST, OSET, ANY -> true;
        default -> false;
    };
}

private Term parseComplexTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }

    int tokenKind = getNextTokenKind();
    return switch (tokenKind) {
        case OLIST -> ListTerm(db, freg);
        case OSET -> SetTerm(db, freg);
        case ANY -> AnonymousVariableTerm();
        default -> throwUnexpectedTokenException();
    };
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
    return switch (tokenKind) {
        case SYMBOL -> SymbolicTerm();
        case VARIABLE -> VariableTerm();
        default -> throwUnexpectedTokenException();
    };
}

private int getNextTokenKind() throws ParseException {
    return (jj_ntk == -1) ? jj_ntk() : jj_ntk;
}

private ParseException throwUnexpectedTokenException() throws ParseException {
    jj_consume_token(-1);
    throw new ParseException();
}

private void logTermIfVerbose(Term term) {
    if (verbose) {
        System.out.println(term);
    }
}