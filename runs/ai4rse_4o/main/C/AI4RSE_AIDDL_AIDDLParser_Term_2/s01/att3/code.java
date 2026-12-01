final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parsePrimaryTerm(db, freg);
    term = parseOptionalAssociations(db, freg, term);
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
    return switch (tokenKind) {
        case RATIONAL, SCIREAL, REAL, INF, NAN, VARIABLE, STRING, SYMBOL, SREF, FREF -> true;
        default -> false;
    };
}

private Term parseBasicTerm(int tokenKind, Container db, FunctionRegistry freg) throws ParseException {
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

    return switch (getNextTokenKind()) {
        case OLIST -> ListTerm(db, freg);
        case OSET -> SetTerm(db, freg);
        case ANY -> AnonymousVariableTerm();
        default -> throwUnexpectedTokenException();
    };
}

private Term parseOptionalAssociations(Container db, FunctionRegistry freg, Term term) throws ParseException {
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
    return switch (getNextTokenKind()) {
        case SYMBOL -> SymbolicTerm();
        case VARIABLE -> VariableTerm();
        default -> throwUnexpectedTokenException();
    };
}

private void logTerm(Term term) {
    if (verbose) {
        System.out.println(term);
    }
}

private int getNextTokenKind() {
    return (jj_ntk == -1) ? jj_ntk() : jj_ntk;
}

private ParseException throwUnexpectedTokenException() throws ParseException {
    jj_consume_token(-1);
    throw new ParseException();
}