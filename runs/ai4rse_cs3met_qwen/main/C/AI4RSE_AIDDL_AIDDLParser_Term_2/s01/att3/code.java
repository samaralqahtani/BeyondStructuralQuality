final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parseBasicTerm(db, freg);
    term = applyTermModifiers(db, freg, term);
    
    if (verbose) {
        System.out.println(term);
    }
    
    return term;
}

private Term parseBasicTerm(Container db, FunctionRegistry freg) throws ParseException {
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
            return parseCompositeTerm(db, freg);
        default:
            reportParseError(2);
            return null;
    }
}

private int getTokenKind() {
    return (jj_ntk == -1) ? jj_ntk() : jj_ntk;
}

private Term parseCompositeTerm(Container db, FunctionRegistry freg) throws ParseException {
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
            reportParseError(1);
            return null;
    }
}

private Term applyTermModifiers(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }
    
    if (jj_2_4(2)) {
        return parseKeyValueAssociation(db, freg, term);
    } else {
        return parseReferenceModifier(db, freg, term);
    }
}

private Term parseKeyValueAssociation(Container db, FunctionRegistry freg, Term term) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceModifier(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (getTokenKind() != REF) {
        reportParseError(4);
        return term;
    }
    
    jj_consume_token(REF);
    Term value = parseReferenceValue();
    Term referenceTerm = buildReferenceTerm(db, term, value);
    
    if (jj_2_3(2)) {
        return parseReferenceAssociation(db, freg, referenceTerm);
    }
    
    return referenceTerm;
}

private Term parseReferenceValue() throws ParseException {
    switch (getTokenKind()) {
        case SYMBOL:
            return SymbolicTerm();
        case VARIABLE:
            return VariableTerm();
        default:
            reportParseError(3);
            return null;
    }
}

private Term buildReferenceTerm(Container db, Term term, Term value) {
    Term resolvedModName = db.resolveModuleAlias(Parser.getCurrentModule(), value);
    return resolvedModName != null 
        ? Term.ref(term, value, resolvedModName) 
        : Term.ref(term, value);
}

private Term parseReferenceAssociation(Container db, FunctionRegistry freg, Term term) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private void reportParseError(int errorIndex) throws ParseException {
    jj_la1[errorIndex] = jj_gen;
    jj_consume_token(-1);
    throw new ParseException();
}