final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parsePrimaryTerm(db, freg);
    term = parseTermExtensions(db, freg, term);
    logVerbose(term);
    return term;
}

private Term parsePrimaryTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }
    
    switch (getToken()) {
        case RATIONAL: return RationalTerm();
        case SCIREAL: 
        case REAL: return RealTerm();
        case INF: return InfTerm();
        case NAN: return NanTerm();
        case VARIABLE: return VariableTerm();
        case STRING: return StringTerm();
        case SYMBOL: return SymbolicTerm();
        case SREF: return SelfReferenceTerm(db, freg);
        case FREF: return FunctionReferenceTerm(db, freg);
        case OTUPLE:
        case OLIST:
        case OSET:
        case ANY: return parseCollectionTerm(db, freg);
        default: throwParseError(2);
    }
}

private int getToken() {
    return (jj_ntk == -1) ? jj_ntk() : jj_ntk;
}

private Term parseCollectionTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }
    
    switch (getToken()) {
        case OLIST: return ListTerm(db, freg);
        case OSET: return SetTerm(db, freg);
        case ANY: return AnonymousVariableTerm();
        default: throwParseError(1);
    }
}

private Term parseTermExtensions(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }
    
    if (jj_2_4(2)) {
        return parseKeyValueAssociation(db, freg, term);
    }
    
    return parseReferenceExtension(db, freg, term);
}

private Term parseKeyValueAssociation(Container db, FunctionRegistry freg, Term term) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceExtension(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (getToken() != REF) {
        throwParseError(4);
    }
    
    jj_consume_token(REF);
    Term value = parseReferenceTarget();
    Term resolvedModName = db.resolveModuleAlias(Parser.getCurrentModule(), value);
    
    Term result = (resolvedModName != null) ? 
        Term.ref(term, value, resolvedModName) : 
        Term.ref(term, value);
        
    return parseOptionalKeyValueSuffix(db, freg, result);
}

private Term parseReferenceTarget() throws ParseException {
    switch (getToken()) {
        case SYMBOL: return SymbolicTerm();
        case VARIABLE: return VariableTerm();
        default: throwParseError(3);
    }
}

private Term parseOptionalKeyValueSuffix(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (jj_2_3(2)) {
        jj_consume_token(ASSOC);
        Term value = Term(db, freg);
        return Term.keyVal(term, value);
    }
    return term;
}

private void throwParseError(int errorIndex) throws ParseException {
    jj_la1[errorIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}

private void logVerbose(Term term) {
    if (verbose) {
        System.out.println(term);
    }
}