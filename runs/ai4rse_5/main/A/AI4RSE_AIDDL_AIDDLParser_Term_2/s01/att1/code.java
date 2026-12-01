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
            jj_la1[2] = jj_gen;
            jj_consume_token(-1);
            throw new ParseException();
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
            jj_la1[1] = jj_gen;
            jj_consume_token(-1);
            throw new ParseException();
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
        return parseKeyValueTerm(term, db, freg);
    }

    return parseReferenceTerm(term, db, freg);
}

private Term parseReferenceTerm(
        Term term,
        Container db,
        FunctionRegistry freg) throws ParseException {
    if (nextTokenKind() != REF) {
        jj_la1[4] = jj_gen;
        jj_consume_token(-1);
        throw new ParseException();
    }

    jj_consume_token(REF);
    Term moduleName = parseReferenceModuleName();
    Term resolvedModuleName =
            db.resolveModuleAlias(Parser.getCurrentModule(), moduleName);

    Term reference = resolvedModuleName == null
            ? Term.ref(term, moduleName)
            : Term.ref(term, moduleName, resolvedModuleName);

    return jj_2_3(2)
            ? parseKeyValueTerm(reference, db, freg)
            : reference;
}

private Term parseReferenceModuleName() throws ParseException {
    switch (nextTokenKind()) {
        case SYMBOL:
            return SymbolicTerm();
        case VARIABLE:
            return VariableTerm();
        default:
            jj_la1[3] = jj_gen;
            jj_consume_token(-1);
            throw new ParseException();
    }
}

private Term parseKeyValueTerm(
        Term key,
        Container db,
        FunctionRegistry freg) throws ParseException {
    jj_consume_token(ASSOC);
    return Term.keyVal(key, Term(db, freg));
}

private int nextTokenKind() {
    return jj_ntk == -1 ? jj_ntk() : jj_ntk;
}