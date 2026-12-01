@FunctionalInterface
private interface TermParser {
    Term parse(Container db, FunctionRegistry freg) throws ParseException;
}

private final int[] baseTermKinds = {
        RATIONAL, SCIREAL, REAL, INF, NAN, VARIABLE, STRING, SYMBOL,
        SREF, FREF, OTUPLE, OLIST, OSET, ANY
};

private final TermParser[] baseTermParsers = {
        (db, freg) -> RationalTerm(),
        (db, freg) -> RealTerm(),
        (db, freg) -> RealTerm(),
        (db, freg) -> InfTerm(),
        (db, freg) -> NanTerm(),
        (db, freg) -> VariableTerm(),
        (db, freg) -> StringTerm(),
        (db, freg) -> SymbolicTerm(),
        this::SelfReferenceTerm,
        this::FunctionReferenceTerm,
        this::parseCompositeTerm,
        this::parseCompositeTerm,
        this::parseCompositeTerm,
        this::parseCompositeTerm
};

private final int[] compositeTermKinds = {
        OLIST, OSET, ANY
};

private final TermParser[] compositeTermParsers = {
        (db, freg) -> ListTerm(db, freg),
        (db, freg) -> SetTerm(db, freg),
        (db, freg) -> AnonymousVariableTerm()
};

private final int[] referenceNameKinds = {
        SYMBOL, VARIABLE
};

private final TermParser[] referenceNameParsers = {
        (db, freg) -> SymbolicTerm(),
        (db, freg) -> VariableTerm()
};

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

    return dispatchTerm(
            nextTokenKind(),
            baseTermKinds,
            baseTermParsers,
            2,
            db,
            freg);
}

private Term parseCompositeTerm(Container db, FunctionRegistry freg)
        throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }

    return dispatchTerm(
            nextTokenKind(),
            compositeTermKinds,
            compositeTermParsers,
            1,
            db,
            freg);
}

private Term parseTermSuffix(
        Term term,
        Container db,
        FunctionRegistry freg) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }

    return jj_2_4(2)
            ? parseAssociation(term, db, freg)
            : parseReference(term, db, freg);
}

private Term parseAssociation(
        Term key,
        Container db,
        FunctionRegistry freg) throws ParseException {
    jj_consume_token(ASSOC);
    return Term.keyVal(key, Term(db, freg));
}

private Term parseReference(
        Term term,
        Container db,
        FunctionRegistry freg) throws ParseException {
    consumeReferenceToken();

    Term referenceName = dispatchTerm(
            nextTokenKind(),
            referenceNameKinds,
            referenceNameParsers,
            3,
            db,
            freg);

    Term referencedTerm = createReference(term, referenceName, db);

    return jj_2_3(2)
            ? parseAssociation(referencedTerm, db, freg)
            : referencedTerm;
}

private void consumeReferenceToken() throws ParseException {
    if (nextTokenKind() != REF) {
        failParsing(4);
    }

    jj_consume_token(REF);
}

private Term createReference(
        Term term,
        Term referenceName,
        Container db) {
    Term resolvedModuleName = db.resolveModuleAlias(
            Parser.getCurrentModule(),
            referenceName);

    return resolvedModuleName == null
            ? Term.ref(term, referenceName)
            : Term.ref(term, referenceName, resolvedModuleName);
}

private Term dispatchTerm(
        int tokenKind,
        int[] tokenKinds,
        TermParser[] parsers,
        int lookaheadIndex,
        Container db,
        FunctionRegistry freg) throws ParseException {
    for (int index = 0; index < tokenKinds.length; index++) {
        if (tokenKinds[index] == tokenKind) {
            return parsers[index].parse(db, freg);
        }
    }

    failParsing(lookaheadIndex);
    throw new ParseException();
}

private int nextTokenKind() {
    return jj_ntk == -1 ? jj_ntk() : jj_ntk;
}

private void failParsing(int lookaheadIndex) throws ParseException {
    jj_la1[lookaheadIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}