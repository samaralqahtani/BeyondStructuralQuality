public final Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parseBaseTerm(db, freg);
    term = parseTermSuffix(term, db, freg);

    if (verbose) {
        System.out.println(term);
    }

    return term;
}

private Term parseBaseTerm(Container db, FunctionRegistry freg) throws ParseException {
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
            return parseCompositeTerm(db, freg);
        default:
            throw unexpectedToken(2);
    }
}

private Term parseCompositeTerm(Container db, FunctionRegistry freg)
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
            throw unexpectedToken(1);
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

    return parseReferenceSuffix(term, db, freg);
}

private Term parseReferenceSuffix(
        Term term,
        Container db,
        FunctionRegistry freg) throws ParseException {
    if (nextTokenKind() != REF) {
        throw unexpectedToken(4);
    }

    jj_consume_token(REF);

    Term reference = parseReferenceName();
    Term resolvedModuleName =
            db.resolveModuleAlias(Parser.getCurrentModule(), reference);

    Term referencedTerm = resolvedModuleName == null
            ? Term.ref(term, reference)
            : Term.ref(term, reference, resolvedModuleName);

    if (!jj_2_3(2)) {
        return referencedTerm;
    }

    jj_consume_token(ASSOC);
    return Term.keyVal(referencedTerm, Term(db, freg));
}

private Term parseReferenceName() throws ParseException {
    switch (nextTokenKind()) {
        case SYMBOL:
            return SymbolicTerm();
        case VARIABLE:
            return VariableTerm();
        default:
            throw unexpectedToken(3);
    }
}

private int nextTokenKind() {
    return jj_ntk == -1 ? jj_ntk() : jj_ntk;
}

private ParseException unexpectedToken(int lookaheadIndex)
        throws ParseException {
    jj_la1[lookaheadIndex] = jj_gen;
    jj_consume_token(-1);
    return new ParseException();
}