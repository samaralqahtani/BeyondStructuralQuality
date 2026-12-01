final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parsePrimaryTerm(db, freg);
    term = parseOptionalModifiers(term, db, freg);
    
    if (verbose) {
        System.out.println(term);
    }
    
    return term;
}

private Term parsePrimaryTerm(Container db, FunctionRegistry freg) throws ParseException {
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
            return parseStructuredTerm(db, freg);
        default:
            handleParseError(2);
            return null;
    }
}

private Term parseStructuredTerm(Container db, FunctionRegistry freg) throws ParseException {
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
            return null;
    }
}

private Term parseOptionalModifiers(Term term, Container db, FunctionRegistry freg) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }
    
    if (jj_2_4(2)) {
        return parseKeyValueModifier(term, db, freg);
    }
    
    return parseReferenceModifier(term, db, freg);
}

private Term parseKeyValueModifier(Term term, Container db, FunctionRegistry freg) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceModifier(Term term, Container db, FunctionRegistry freg) throws ParseException {
    if ((jj_ntk == -1) ? jj_ntk() : jj_ntk != REF) {
        handleParseError(4);
        return null;
    }
    
    jj_consume_token(REF);
    Term value = parseReferenceTarget();
    Term resolvedModName = db.resolveModuleAlias(Parser.getCurrentModule(), value);
    
    Term result = (resolvedModName != null) 
        ? Term.ref(term, value, resolvedModName) 
        : Term.ref(term, value);
        
    return parseOptionalKeyValueSuffix(result, db, freg);
}

private Term parseReferenceTarget() throws ParseException {
    switch ((jj_ntk == -1) ? jj_ntk() : jj_ntk) {
        case SYMBOL:
            return SymbolicTerm();
        case VARIABLE:
            return VariableTerm();
        default:
            handleParseError(3);
            return null;
    }
}

private Term parseOptionalKeyValueSuffix(Term term, Container db, FunctionRegistry freg) throws ParseException {
    if (!jj_2_3(2)) {
        return term;
    }
    
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private void handleParseError(int laIndex) throws ParseException {
    jj_la1[laIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}