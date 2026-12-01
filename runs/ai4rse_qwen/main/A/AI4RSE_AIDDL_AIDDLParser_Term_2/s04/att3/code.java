```java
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
            return parseCollectionTerm(db, freg);
        default:
            reportParseError(2);
            return null;
    }
}

private Term parseCollectionTerm(Container db, FunctionRegistry freg) throws ParseException {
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

private Term parseOptionalModifiers(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }
    
    if (jj_2_4(2)) {
        return parseKeyValueAssociation(db, freg, term);
    }
    
    return parseReferenceModifier(db, freg, term);
}

private Term parseKeyValueAssociation(Container db, FunctionRegistry freg, Term term) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceModifier(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (getTokenKind() != REF) {