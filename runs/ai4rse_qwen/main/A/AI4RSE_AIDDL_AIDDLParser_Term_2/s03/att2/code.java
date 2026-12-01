final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parseBaseTerm(db, freg);
    term = parseTermModifiers(db, freg, term);
    logTermIfVerbose(term);
    return term;
}

private Term parseBaseTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }
    
    int token = (jj_ntk == -1) ? jj_ntk() : jj_ntk;
    switch (token) {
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
            return parseComplexBaseTerm(db, freg);
        default:
            handleParseError(2);
            return null; // Unreachable due to exception
    }
}

private Term parseComplexBaseTerm(Container db, FunctionRegistry freg) throws ParseException {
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

private Term parseTermModifiers(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }
    
    if (jj_2_4(2)) {
        return parseKeyValAssociation(db, freg, term);
    }
    
    return parseReferenceModifier(db, freg, term);
}

private Term parseKeyValAssociation(Container db, FunctionRegistry freg, Term term) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceModifier(Container db, FunctionRegistry freg, Term term) throws ParseException {
    switch ((jj_ntk == -1) ? jj_ntk() : jj_ntk) {
        case REF:
            return parseFullReference(db, freg, term);
        default:
            handleParseError(4);
            return null; // Unreachable due to exception
    }
}

private Term parseFullReference(Container db, FunctionRegistry freg, Term term) throws ParseException {
    jj_consume_token(REF);
    Term value = parseReferenceValue();
    Term resolvedModName = db.resolveModuleAlias(Parser.getCurrentModule(), value);
    
    Term refTerm = (resolvedModName != null) ? 
        Term.ref(term, value, resolvedModName) : 
        Term.ref(term, value);
        
    return parseOptionalKeyValAfterReference(db, freg, refTerm);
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

private Term parseOptionalKeyValAfterReference(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (jj_2_3(2)) {
        return parseKeyValAssociation(db, freg, term);
    }
    return term;
}

private void handleParseError(int laIndex) throws ParseException {
    jj_la1[laIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}

private void logTermIfVerbose(Term term) {
    if (verbose) {
        System.out.println(term);
    }
}