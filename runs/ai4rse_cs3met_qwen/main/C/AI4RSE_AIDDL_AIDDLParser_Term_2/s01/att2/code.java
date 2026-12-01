final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parsePrimaryTerm(db, freg);
    term = parseOptionalModifiers(db, freg, term);
    
    if (verbose) {
        System.out.println(term);
    }
    
    return term;
}

private Term parsePrimaryTerm(Container db, FunctionRegistry freg) throws ParseException {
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
            return parseCollectionTerm(db, freg);
        default:
            handleParseError(jj_la1_0, 2);
            return null;
    }
}

private int getTokenType() throws ParseException {
    return (jj_ntk == -1) ? jj_ntk() : jj_ntk;
}

private Term parseCollectionTerm(Container db, FunctionRegistry freg) throws ParseException {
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
            handleParseError(jj_la1_0, 1);
            return null;
    }
}

private Term parseOptionalModifiers(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }
    
    if (jj_2_4(2)) {
        return parseAssociationModifier(freg, db, term);
    }
    
    return parseReferenceModifier(freg, db, term);
}

private Term parseAssociationModifier(FunctionRegistry freg, Container db, Term term) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceModifier(FunctionRegistry freg, Container db, Term term) throws ParseException {
    switch (getTokenType()) {
        case REF:
            return processReferenceWithPossibleAssociation(freg, db, term);
        default:
            handleParseError(jj_la1_0, 4);
            return null;
    }
}

private Term processReferenceWithPossibleAssociation(FunctionRegistry freg, Container db, Term term) throws ParseException {
    jj_consume_token(REF);
    Term value = parseReferenceValue();
    Term result = createReferenceTerm(db, term, value);
    
    if (jj_2_3(2)) {
        return addAssociationToReference(freg, db, result);
    }
    return result;
}

private Term parseReferenceValue() throws ParseException {
    switch (getTokenType()) {
        case SYMBOL:
            return SymbolicTerm();
        case VARIABLE:
            return VariableTerm();
        default:
            handleParseError(jj_la1_0, 3);
            return null;
    }
}

private Term createReferenceTerm(Container db, Term term, Term value) {
    Term resolvedModName = db.resolveModuleAlias(Parser.getCurrentModule(), value);
    return (resolvedModName != null) 
        ? Term.ref(term, value, resolvedModName) 
        : Term.ref(term, value);
}

private Term addAssociationToReference(FunctionRegistry freg, Container db, Term term) throws ParseException {
    jj_consume_token(ASSOC);
    Term assocValue = Term(db, freg);
    return Term.keyVal(term, assocValue);
}

private void handleParseError(int[] errorArray, int index) throws ParseException {
    errorArray[index] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}