public final Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parseBaseTerm(db, freg);
    term = parseTermSuffix(term, db, freg);

    if (verbose) {
        System.out.println(term);
    }
    return term;
}

private Term parseBaseTerm(Container db, FunctionRegistry freg)
        throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }

    switch (nextTokenKind()) {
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
            return parseCollectionTerm(db, freg);
        default:
            throwUnexpectedToken(2);
            return null;
    }
}

private Term parseCollectionTerm(Container db, FunctionRegistry freg)
        throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }

    switch (nextTokenKind()) {
        case OLIST:
            return ListTerm(db, freg);
        case OSET:
            return SetTerm(db, freg);
        case ANY:
            return AnonymousVariableTerm();
        default:
            throwUnexpectedToken(1);
            return null;
    }
}

private Term parseTermSuffix(
        Term term,
        Container db,
        FunctionRegistry freg) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }

    if (jj_2_4(2)) {
        jj_consume_token(ASSOC);
        return Term.keyVal(term, Term(db, freg));
    }

    switch (nextTokenKind()) {
        case REF:
            return parseReferenceSuffix(term, db, freg);
        default:
            throwUnexpectedToken(4);
            return null;
    }
}

private Term parseReferenceSuffix(
        Term term,
        Container db,
        FunctionRegistry freg) throws ParseException {
    jj_consume_token(REF);

    Term moduleName = parseReferenceModuleName();
    Term reference = createReference(term, moduleName, db);

    if (!jj_2_3(2)) {
        return reference;
    }

    jj_consume_token(ASSOC);
    return Term.keyVal(reference, Term(db, freg));
}

private Term parseReferenceModuleName() throws ParseException {
    switch (nextTokenKind()) {
        case SYMBOL:
            return SymbolicTerm();
        case VARIABLE:
            return VariableTerm();
        default:
            throwUnexpectedToken(3);
            return null;
    }
}

private Term createReference(Term term, Term moduleName, Container db) {
    Term resolvedModuleName =
            db.resolveModuleAlias(Parser.getCurrentModule(), moduleName);

    if (resolvedModuleName == null) {
        return Term.ref(term, moduleName);
    }
    return Term.ref(term, moduleName, resolvedModuleName);
}

private int nextTokenKind() {
    return jj_ntk == -1 ? jj_ntk() : jj_ntk;
}

private void throwUnexpectedToken(int lookaheadIndex) throws ParseException {
    jj_la1[lookaheadIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}