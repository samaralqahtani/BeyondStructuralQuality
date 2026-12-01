final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parsePrimaryTerm(db, freg);
    term = parsePostfixModifiers(db, freg, term);
    
    if (verbose) {
        System.out.println(term);
    }
    
    return term;
}

private Term parsePrimaryTerm(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_2(4)) {
        return IntegerTerm();
    }
    
    switch (getTokenKind()) {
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
            return parseComplexPrimary(db, freg);
        default:
            handleParseError(2);
            return null; // Unreachable due to exception
    }
}

private int getTokenKind() {
    return (jj_ntk == -1) ? jj_ntk() : jj_ntk;
}

private Term parseComplexPrimary(Container db, FunctionRegistry freg) throws ParseException {
    if (jj_2_1(6)) {
        return TupleTerm(db, freg);
    }
    
    switch (getTokenKind()) {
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

private Term parsePostfixModifiers(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }
    
    if (jj_2_4(2)) {
        return parseKeyValAssociation(freg, db, term);
    }
    
    return parseReferenceModifier(db, freg, term);
}

private Term parseKeyValAssociation(FunctionRegistry freg, Container db, Term term) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceModifier(Container db, FunctionRegistry freg, Term term) throws ParseException {
    switch (getTokenKind()) {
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
    
    Term result = (resolvedModName != null) 
        ? Term.ref(term, value, resolvedModName) 
        : Term.ref(term, value);
        
    return parseOptionalKeyVal(freg, db, result);
}

private Term parseReferenceValue() throws ParseException {
    switch (getTokenKind()) {
        case SYMBOL:
            return SymbolicTerm();
        case VARIABLE:
            return VariableTerm();
        default:
            handleParseError(3);
            return null; // Unreachable due to exception
    }
}

private Term parseOptionalKeyVal(FunctionRegistry freg, Container db, Term term) throws ParseException {
    if (jj_2_3(2)) {
        return parseKeyValAssociation(freg, db, term);
    }
    return term;
}