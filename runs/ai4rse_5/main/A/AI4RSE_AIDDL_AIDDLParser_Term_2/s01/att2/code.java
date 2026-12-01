@FunctionalInterface
private interface TermParser {
    Term parse(Container db, FunctionRegistry freg) throws ParseException;
}

private final java.util.Map<Integer, TermParser> baseTermParsers =
        java.util.Map.ofEntries(
                java.util.Map.entry(RATIONAL, (db, freg) -> RationalTerm()),
                java.util.Map.entry(SCIREAL, (db, freg) -> RealTerm()),
                java.util.Map.entry(REAL, (db, freg) -> RealTerm()),
                java.util.Map.entry(INF, (db, freg) -> InfTerm()),
                java.util.Map.entry(NAN, (db, freg) -> NanTerm()),
                java.util.Map.entry(VARIABLE, (db, freg) -> VariableTerm()),
                java.util.Map.entry(STRING, (db, freg) -> StringTerm()),
                java.util.Map.entry(SYMBOL, (db, freg) -> SymbolicTerm()),
                java.util.Map.entry(SREF, this::SelfReferenceTerm),
                java.util.Map.entry(FREF, this::FunctionReferenceTerm),
                java.util.Map.entry(OTUPLE, this::parseCompositeTerm),
                java.util.Map.entry(OLIST, this::parseCompositeTerm),
                java.util.Map.entry(OSET, this::parseCompositeTerm),
                java.util.Map.entry(ANY, this::parseCompositeTerm)
        );

private final java.util.Map<Integer, TermParser> compositeTermParsers =
        java.util.Map.of(
                OLIST, (db, freg) -> ListTerm(db, freg),
                OSET, (db, freg) -> SetTerm(db, freg),
                ANY, (db, freg) -> AnonymousVariableTerm()
        );

private final java.util.Map<Integer, TermParser> referenceNameParsers =
        java.util.Map.of(
                SYMBOL, (db, freg) -> SymbolicTerm(),
                VARIABLE, (db, freg) -> VariableTerm()
        );

public final Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parseBaseTerm(db, freg);
    term = parseSuffix(term, db, freg);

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

    return parseUsing(baseTermParsers, db, freg, 2);
}

private Term parseCompositeTerm(Container db, FunctionRegistry freg)
        throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }

    return parseUsing(compositeTermParsers, db, freg, 1);
}

private Term parseSuffix(Term term, Container db, FunctionRegistry freg)
        throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }

    if (jj_2_4(2)) {
        return parseAssociation(term, db, freg);
    }

    return parseReference(term, db, freg);
}

private Term parseReference(Term term, Container db, FunctionRegistry freg)
        throws ParseException {
    consumeExpected(REF, 4);

    Term moduleName = parseUsing(referenceNameParsers, db, freg, 3);
    Term reference = createReference(term, moduleName, db);

    if (jj_2_3(2)) {
        return parseAssociation(reference, db, freg);
    }

    return reference;
}

private Term createReference(Term term, Term moduleName, Container db) {
    Term resolvedModuleName =
            db.resolveModuleAlias(Parser.getCurrentModule(), moduleName);

    if (resolvedModuleName == null) {
        return Term.ref(term, moduleName);
    }

    return Term.ref(term, moduleName, resolvedModuleName);
}

private Term parseAssociation(
        Term key,
        Container db,
        FunctionRegistry freg) throws ParseException {
    jj_consume_token(ASSOC);
    return Term.keyVal(key, Term(db, freg));
}

private Term parseUsing(
        java.util.Map<Integer, TermParser> parsers,
        Container db,
        FunctionRegistry freg,
        int lookaheadIndex) throws ParseException {
    TermParser parser = parsers.get(nextTokenKind());

    if (parser == null) {
        throw unexpectedToken(lookaheadIndex);
    }

    return parser.parse(db, freg);
}

private void consumeExpected(int tokenKind, int lookaheadIndex)
        throws ParseException {
    if (nextTokenKind() != tokenKind) {
        throw unexpectedToken(lookaheadIndex);
    }

    jj_consume_token(tokenKind);
}

private ParseException unexpectedToken(int lookaheadIndex)
        throws ParseException {
    jj_la1[lookaheadIndex] = jj_gen;
    jj_consume_token(-1);
    return new ParseException();
}

private int nextTokenKind() {
    if (jj_ntk == -1) {
        return jj_ntk();
    }

    return jj_ntk;
}