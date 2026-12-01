final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parsePrimaryTerm(db, freg);
    term = parseAssociations(term, db, freg);
    logTerm(term);
    return term;
}

private Term parsePrimaryTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }

    switch (getNextTokenKind()) {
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
        case OTUPLE:
        case OLIST:
        case OSET:
        case ANY:
            return parseStructuredTerm(db, freg);
        default:
            throwUnexpectedTokenException();
            return null; // Unreachable, but required for compilation
    }
}

private Term parseStructuredTerm(Container db, FunctionRegistry freg) throws ParseException {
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
    return null; // Unreachable, but required for compilation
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
    switch (getNextTokenKind()) {
        case SYMBOL:
            return SymbolicTerm();
        case VARIABLE:
            return VariableTerm();
        default:
            throwUnexpectedTokenException();
            return null; // Unreachable, but required for compilation
    }
}

private int getNextTokenKind() {
    return (jj_ntk == -1) ? jj_ntk() : jj_ntk;
}

private void throwUnexpectedTokenException() throws ParseException {
    jj_consume_token(-1);
    throw new ParseException();
}

private void logTerm(Term term) {
    if (verbose) {
        System.out.println(term);
    }
}