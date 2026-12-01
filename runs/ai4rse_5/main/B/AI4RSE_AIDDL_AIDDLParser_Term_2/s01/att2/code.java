private interface TermParser {
    Term parse(AIDDLParser parser, Container db, FunctionRegistry freg)
            throws ParseException;
}

private static final TermParser INVALID_BASE_TERM =
        (parser, db, freg) -> parser.unexpectedTerm(2);

private static final TermParser INVALID_STRUCTURED_TERM =
        (parser, db, freg) -> parser.unexpectedTerm(1);

private static final TermParser INVALID_REFERENCE_NAME =
        (parser, db, freg) -> parser.unexpectedTerm(3);

private static final java.util.Map<Integer, TermParser> BASE_TERM_PARSERS =
        createBaseTermParsers();

private static final java.util.Map<Integer, TermParser> STRUCTURED_TERM_PARSERS =
        createStructuredTermParsers();

private static final java.util.Map<Integer, TermParser> REFERENCE_NAME_PARSERS =
        createReferenceNameParsers();

private static java.util.Map<Integer, TermParser> createBaseTermParsers() {
    java.util.Map<Integer, TermParser> parsers =
            new java.util.HashMap<Integer, TermParser>();

    parsers.put(RATIONAL, (parser, db, freg) -> parser.RationalTerm());
    parsers.put(SCIREAL, (parser, db, freg) -> parser.RealTerm());
    parsers.put(REAL, (parser, db, freg) -> parser.RealTerm());
    parsers.put(INF, (parser, db, freg) -> parser.InfTerm());
    parsers.put(NAN, (parser, db, freg) -> parser.NanTerm());
    parsers.put(VARIABLE, (parser, db, freg) -> parser.VariableTerm());
    parsers.put(STRING, (parser, db, freg) -> parser.StringTerm());
    parsers.put(SYMBOL, (parser, db, freg) -> parser.SymbolicTerm());
    parsers.put(SREF, (parser, db, freg) ->
            parser.SelfReferenceTerm(db, freg));
    parsers.put(FREF, (parser, db, freg) ->
            parser.FunctionReferenceTerm(db, freg));

    TermParser structuredParser =
            (parser, db, freg) -> parser.parseStructuredTerm(db, freg);
    parsers.put(OTUPLE, structuredParser);
    parsers.put(OLIST, structuredParser);
    parsers.put(OSET, structuredParser);
    parsers.put(ANY, structuredParser);

    return parsers;
}

private static java.util.Map<Integer, TermParser> createStructuredTermParsers() {
    java.util.Map<Integer, TermParser> parsers =
            new java.util.HashMap<Integer, TermParser>();

    parsers.put(OLIST, (parser, db, freg) -> parser.ListTerm(db, freg));
    parsers.put(OSET, (parser, db, freg) -> parser.SetTerm(db, freg));
    parsers.put(ANY, (parser, db, freg) -> parser.AnonymousVariableTerm());

    return parsers;
}

private static java.util.Map<Integer, TermParser> createReferenceNameParsers() {
    java.util.Map<Integer, TermParser> parsers =
            new java.util.HashMap<Integer, TermParser>();

    parsers.put(SYMBOL, (parser, db, freg) -> parser.SymbolicTerm());
    parsers.put(VARIABLE, (parser, db, freg) -> parser.VariableTerm());

    return parsers;
}

public final Term Term(Container db, FunctionRegistry freg)
        throws ParseException {
    Term term = parseBaseTerm(db, freg);
    term = parseTermSuffix(term, db, freg);
    printTerm(term);
    return term;
}

private Term parseBaseTerm(Container db, FunctionRegistry freg)
        throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }

    return BASE_TERM_PARSERS
            .getOrDefault(nextTokenKind(), INVALID_BASE_TERM)
            .parse(this, db, freg);
}

private Term parseStructuredTerm(Container db, FunctionRegistry freg)
        throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }

    return STRUCTURED_TERM_PARSERS
            .getOrDefault(nextTokenKind(), INVALID_STRUCTURED_TERM)
            .parse(this, db, freg);
}

private Term parseTermSuffix(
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

    Term moduleName = REFERENCE_NAME_PARSERS
            .getOrDefault(nextTokenKind(), INVALID_REFERENCE_NAME)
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

private Term unexpectedTerm(int lookaheadIndex) throws ParseException {
    jj_la1[lookaheadIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}

private int nextTokenKind() {
    return jj_ntk == -1 ? jj_ntk() : jj_ntk;
}

private void printTerm(Term term) {
    if (verbose) {
        System.out.println(term);
    }
}