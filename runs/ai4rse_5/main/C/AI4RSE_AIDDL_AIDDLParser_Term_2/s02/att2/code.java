public final Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parsePrimaryTerm(db, freg);
    term = parseTermSuffix(term, db, freg);

    if (verbose) {
        System.out.println(term);
    }
    return term;
}

private Term parsePrimaryTerm(final Container db, final FunctionRegistry freg)
        throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }

    java.util.Map<Integer, TermParser> parsers =
            new java.util.HashMap<Integer, TermParser>();

    parsers.put(RATIONAL, this::RationalTerm);
    parsers.put(SCIREAL, this::RealTerm);
    parsers.put(REAL, this::RealTerm);
    parsers.put(INF, this::InfTerm);
    parsers.put(NAN, this::NanTerm);
    parsers.put(VARIABLE, this::VariableTerm);
    parsers.put(STRING, this::StringTerm);
    parsers.put(SYMBOL, this::SymbolicTerm);
    parsers.put(SREF, () -> SelfReferenceTerm(db, freg));
    parsers.put(FREF, () -> FunctionReferenceTerm(db, freg));

    TermParser structuredParser = () -> parseStructuredTerm(db, freg);
    parsers.put(OTUPLE, structuredParser);
    parsers.put(OLIST, structuredParser);
    parsers.put(OSET, structuredParser);
    parsers.put(ANY, structuredParser);

    return parseRequired(parsers, nextTokenKind(), 2);
}

private Term parseStructuredTerm(final Container db, final FunctionRegistry freg)
        throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }

    java.util.Map<Integer, TermParser> parsers =
            new java.util.HashMap<Integer, TermParser>();

    parsers.put(OLIST, () -> ListTerm(db, freg));
    parsers.put(OSET, () -> SetTerm(db, freg));
    parsers.put(ANY, this::AnonymousVariableTerm);

    return parseRequired(parsers, nextTokenKind(), 1);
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

    return parseReferenceSuffix(term, db, freg);
}

private Term parseReferenceSuffix(
        Term term,
        Container db,
        FunctionRegistry freg) throws ParseException {
    jj_consume_token(REF);

    Term moduleName = parseReferenceModuleName();
    Term reference = createReference(term, moduleName, db);

    if (jj_2_3(2)) {
        jj_consume_token(ASSOC);
        return Term.keyVal(reference, Term(db, freg));
    }

    return reference;
}

private Term parseReferenceModuleName() throws ParseException {
    java.util.Map<Integer, TermParser> parsers =
            new java.util.HashMap<Integer, TermParser>();

    parsers.put(SYMBOL, this::SymbolicTerm);
    parsers.put(VARIABLE, this::VariableTerm);

    return parseRequired(parsers, nextTokenKind(), 3);
}

private Term createReference(Term term, Term moduleName, Container db) {
    Term resolvedModuleName =
            db.resolveModuleAlias(Parser.getCurrentModule(), moduleName);

    return resolvedModuleName == null
            ? Term.ref(term, moduleName)
            : Term.ref(term, moduleName, resolvedModuleName);
}

private Term parseRequired(
        java.util.Map<Integer, TermParser> parsers,
        int tokenKind,
        int lookaheadIndex) throws ParseException {
    TermParser parser = parsers.get(tokenKind);

    if (parser != null) {
        return parser.parse();
    }

    jj_la1[lookaheadIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}

private int nextTokenKind() {
    return jj_ntk == -1 ? jj_ntk() : jj_ntk;
}

private interface TermParser {
    Term parse() throws ParseException;
}