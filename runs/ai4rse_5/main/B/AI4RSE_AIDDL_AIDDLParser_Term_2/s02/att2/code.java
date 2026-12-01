private interface TermParseAction {
    Term parse(AIDDLParser parser, Container db, FunctionRegistry freg)
            throws ParseException;
}

private static final TermParseAction[] PRIMARY_TERM_PARSERS =
        createPrimaryTermParsers();
private static final TermParseAction[] STRUCTURED_TERM_PARSERS =
        createStructuredTermParsers();
private static final TermParseAction[] REFERENCE_NAME_PARSERS =
        createReferenceNameParsers();

private static TermParseAction[] createPrimaryTermParsers() {
    TermParseAction[] parsers = new TermParseAction[tokenImage.length];

    parsers[RATIONAL] = (parser, db, freg) -> parser.RationalTerm();
    parsers[SCIREAL] = (parser, db, freg) -> parser.RealTerm();
    parsers[REAL] = (parser, db, freg) -> parser.RealTerm();
    parsers[INF] = (parser, db, freg) -> parser.InfTerm();
    parsers[NAN] = (parser, db, freg) -> parser.NanTerm();
    parsers[VARIABLE] = (parser, db, freg) -> parser.VariableTerm();
    parsers[STRING] = (parser, db, freg) -> parser.StringTerm();
    parsers[SYMBOL] = (parser, db, freg) -> parser.SymbolicTerm();
    parsers[SREF] = (parser, db, freg) ->
            parser.SelfReferenceTerm(db, freg);
    parsers[FREF] = (parser, db, freg) ->
            parser.FunctionReferenceTerm(db, freg);

    TermParseAction structuredParser =
            (parser, db, freg) -> parser.parseStructuredTerm(db, freg);
    parsers[OTUPLE] = structuredParser;
    parsers[OLIST] = structuredParser;
    parsers[OSET] = structuredParser;
    parsers[ANY] = structuredParser;

    return parsers;
}

private static TermParseAction[] createStructuredTermParsers() {
    TermParseAction[] parsers = new TermParseAction[tokenImage.length];

    parsers[OLIST] = (parser, db, freg) -> parser.ListTerm(db, freg);
    parsers[OSET] = (parser, db, freg) -> parser.SetTerm(db, freg);
    parsers[ANY] = (parser, db, freg) -> parser.AnonymousVariableTerm();

    return parsers;
}

private static TermParseAction[] createReferenceNameParsers() {
    TermParseAction[] parsers = new TermParseAction[tokenImage.length];

    parsers[SYMBOL] = (parser, db, freg) -> parser.SymbolicTerm();
    parsers[VARIABLE] = (parser, db, freg) -> parser.VariableTerm();

    return parsers;
}

public final Term Term(Container db, FunctionRegistry freg)
        throws ParseException {
    Term term = parsePrimaryTerm(db, freg);
    term = parseOptionalTermSuffix(term, db, freg);
    logTerm(term);
    return term;
}

private Term parsePrimaryTerm(Container db, FunctionRegistry freg)
        throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }

    return requireParser(PRIMARY_TERM_PARSERS, 2).parse(this, db, freg);
}

private Term parseStructuredTerm(Container db, FunctionRegistry freg)
        throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }

    return requireParser(STRUCTURED_TERM_PARSERS, 1)
            .parse(this, db, freg);
}

private Term parseOptionalTermSuffix(
        Term term,
        Container db,
        FunctionRegistry freg) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }

    if (jj_2_4(2)) {
        return parseAssociation(term, db, freg);
    }

    return parseReference(term, db, freg);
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
    jj_consume_token(REF);

    Term moduleName = requireParser(REFERENCE_NAME_PARSERS, 3)
            .parse(this, db, freg);
    Term reference = createReference(term, moduleName, db);

    if (jj_2_3(2)) {
        return parseAssociation(reference, db, freg);
    }

    return reference;
}

private Term createReference(
        Term term,
        Term moduleName,
        Container db) {
    Term resolvedModuleName =
            db.resolveModuleAlias(Parser.getCurrentModule(), moduleName);

    if (resolvedModuleName == null) {
        return Term.ref(term, moduleName);
    }

    return Term.ref(term, moduleName, resolvedModuleName);
}

private TermParseAction requireParser(
        TermParseAction[] parsers,
        int lookaheadIndex) throws ParseException {
    TermParseAction parser = parsers[nextTokenKind()];

    if (parser != null) {
        return parser;
    }

    jj_la1[lookaheadIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}

private int nextTokenKind() {
    return jj_ntk == -1 ? jj_ntk() : jj_ntk;
}

private void logTerm(Term term) {
    if (verbose) {
        System.out.println(term);
    }
}