private interface TermParser {
    Term parse(Container db, FunctionRegistry freg) throws ParseException;
}

private static final int[] PRIMARY_TERM_KINDS = {
    RATIONAL, SCIREAL, REAL, INF, NAN, VARIABLE, STRING, SYMBOL,
    SREF, FREF, OLIST, OSET, ANY
};

private static final int[] TUPLE_CANDIDATE_KINDS = {
    OTUPLE, OLIST, OSET, ANY
};

private static final int[] REFERENCE_NAME_KINDS = {
    SYMBOL, VARIABLE
};

private final TermParser[] primaryTermParsers = {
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
    this::ListTerm,
    this::SetTerm,
    (db, freg) -> AnonymousVariableTerm()
};

private final TermParser[] referenceNameParsers = {
    (db, freg) -> SymbolicTerm(),
    (db, freg) -> VariableTerm()
};

public final Term Term(Container db, FunctionRegistry freg)
        throws ParseException {
    Term term = parsePrimaryTerm(db, freg);
    term = parseSuffix(term, db, freg);

    if (verbose) {
        System.out.println(term);
    }
    return term;
}

private Term parsePrimaryTerm(Container db, FunctionRegistry freg)
        throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }

    int kind = nextTokenKind();
    if (isTupleTerm(kind)) {
        return TupleTerm(db, freg);
    }

    return parseTermByKind(
        kind,
        primaryErrorIndex(kind),
        PRIMARY_TERM_KINDS,
        primaryTermParsers,
        db,
        freg
    );
}

private Term parseSuffix(
        Term term, Container db, FunctionRegistry freg)
        throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }

    if (jj_2_4(2)) {
        return parseKeyValueSuffix(term, db, freg);
    }

    return parseReferenceSuffix(term, db, freg);
}

private Term parseKeyValueSuffix(
        Term key, Container db, FunctionRegistry freg)
        throws ParseException {
    jj_consume_token(ASSOC);
    return Term.keyVal(key, Term(db, freg));
}

private Term parseReferenceSuffix(
        Term term, Container db, FunctionRegistry freg)
        throws ParseException {
    jj_consume_token(REF);

    Term moduleName = parseReferenceName(db, freg);
    Term reference = createReference(term, moduleName, db);

    if (jj_2_3(2)) {
        return parseKeyValueSuffix(reference, db, freg);
    }
    return reference;
}

private Term parseReferenceName(Container db, FunctionRegistry freg)
        throws ParseException {
    return parseTermByKind(
        nextTokenKind(),
        3,
        REFERENCE_NAME_KINDS,
        referenceNameParsers,
        db,
        freg
    );
}

private Term createReference(
        Term term, Term moduleName, Container db) {
    Term resolvedModuleName =
        db.resolveModuleAlias(Parser.getCurrentModule(), moduleName);

    if (resolvedModuleName == null) {
        return Term.ref(term, moduleName);
    }
    return Term.ref(term, moduleName, resolvedModuleName);
}

private Term parseTermByKind(
        int kind,
        int errorIndex,
        int[] supportedKinds,
        TermParser[] parsers,
        Container db,
        FunctionRegistry freg) throws ParseException {
    for (int i = 0; i < supportedKinds.length; i++) {
        if (supportedKinds[i] == kind) {
            return parsers[i].parse(db, freg);
        }
    }
    return unexpectedTerm(errorIndex);
}

private boolean isTupleTerm(int kind) {
    return contains(TUPLE_CANDIDATE_KINDS, kind) && jj_2_1(6);
}

private boolean contains(int[] kinds, int kind) {
    for (int candidate : kinds) {
        if (candidate == kind) {
            return true;
        }
    }
    return false;
}

private int primaryErrorIndex(int kind) {
    return kind == OTUPLE ? 1 : 2;
}

private int nextTokenKind() {
    return jj_ntk == -1 ? jj_ntk() : jj_ntk;
}

private Term unexpectedTerm(int errorIndex) throws ParseException {
    jj_la1[errorIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}