final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parseBasicTerm(db, freg);
    term = applyTermModifiers(term, db, freg);
    
    if (verbose) {
        System.out.println(term);
    }
    
    return term;
}

private Term parseBasicTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }
    
    switch (getTokenType()) {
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
            return null; // Unreachable due to exception
    }
}

private int getTokenType() {
    return (jj_ntk == -1) ? jj_ntk() : jj_ntk;
}

private Term parseStructuredTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }
    
    switch (getTokenType()) {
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

private void handleParseError(int laIndex) throws ParseException {
    jj_la1[laIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}

private Term applyTermModifiers(Term term, Container db, FunctionRegistry freg) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }
    
    return jj_2_4(2) ? 
        parseKeyValueModifier(term, db, freg) : 
        parseReferenceModifier(term, db, freg);
}

private Term parseKeyValueModifier(Term term, Container db, FunctionRegistry freg) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceModifier(Term term, Container db, FunctionRegistry freg) throws ParseException {
    if (getTokenType() != REF) {
        handleParseError(4);
    }
    
    return parseReferenceWithOptionalAssociation(term, db, freg);
}

private Term parseReferenceWithOptionalAssociation(Term term, Container db, FunctionRegistry freg) throws ParseException {
    jj_consume_token(REF);
    
    Term value = parseReferenceTarget();
    Term resolvedModName = db.resolveModuleAlias(Parser.getCurrentModule(), value);
    
    Term result = resolvedModName != null ? 
        Term.ref(term, value, resolvedModName) : 
        Term.ref(term, value);
    
    return jj_2_3(2) ? 
        appendAssociationToReference(result, db, freg) : 
        result;
}

private Term parseReferenceTarget() throws ParseException {
    switch (getTokenType()) {
        case SYMBOL:
            return SymbolicTerm();
        case VARIABLE:
            return VariableTerm();
        default:
            handleParseError(3);
            return null; // Unreachable due to exception
    }
}

private Term appendAssociationToReference(Term referenceTerm, Container db, FunctionRegistry freg) throws ParseException {
    jj_consume_token(ASSOC);
    Term assocValue = Term(db, freg);
    return Term.keyVal(referenceTerm, assocValue);
}