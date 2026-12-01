final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parseBasicTerm(db, freg);
    term = parsePostfixModifiers(term, db, freg);
    logTermIfVerbose(term);
    return term;
}

private Term parseBasicTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }
    
    switch ((jj_ntk == -1) ? jj_ntk() : jj_ntk) {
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
            return parseComplexTerm(db, freg);
        default:
            handleParseError(2);
            return null; // Unreachable due to exception
    }
}

private Term parseComplexTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }
    
    switch ((jj_ntk == -1) ? jj_ntk() : jj_ntk) {
        case OLIST:
            return ListTerm(db, freg);
        case OSET:
            return SetTerm(db, freg);
        case ANY:
            return AnonymousVariableTerm();
        default:
            handleParseError(1);
            return null; // Unreachable due to exception
    }
}

private Term parsePostfixModifiers(Term term, Container db, FunctionRegistry freg) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }
    
    if (jj_2_4(2)) {
        return parseKeyValueAssociation(term, db, freg);
    }
    
    return parseReferenceModifier(term, db, freg);
}

private Term parseKeyValueAssociation(Term term, Container db, FunctionRegistry freg) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceModifier(Term term, Container db, FunctionRegistry freg) throws ParseException {
    switch ((jj_ntk == -1) ? jj_ntk() : jj_ntk) {
        case REF:
            return parseFullReference(term, db, freg);
        default:
            handleParseError(4);
            return null; // Unreachable due to exception
    }
}

private Term parseFullReference(Term term, Container db, FunctionRegistry freg) throws ParseException {
    jj_consume_token(REF);
    Term value = parseReferenceValue();
    Term result = createReferenceTerm(term, value, db);
    
    if (jj_2_3(2)) {
        result = parseOptionalKeyValueAssociation(result, db, freg);
    }
    
    return result;
}

private Term parseReferenceValue() throws ParseException {
    switch ((jj_ntk == -1) ? jj_ntk() : jj_ntk) {
        case SYMBOL:
            return SymbolicTerm();
        case VARIABLE:
            return VariableTerm();
        default:
            handleParseError(3);
            return null; // Unreachable due to exception
    }
}

private Term createReferenceTerm(Term term, Term value, Container db) {
    Term resolvedModName = db.resolveModuleAlias(Parser.getCurrentModule(), value);
    return (resolvedModName != null) 
        ? Term.ref(term, value, resolvedModName)
        : Term.ref(term, value);
}

private Term parseOptionalKeyValueAssociation(Term term, Container db, FunctionRegistry freg) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private void handleParseError(int errorIndex) throws ParseException {
    jj_la1[errorIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}

private void logTermIfVerbose(Term term) {
    if (verbose) {
        System.out.println(term);
    }
}