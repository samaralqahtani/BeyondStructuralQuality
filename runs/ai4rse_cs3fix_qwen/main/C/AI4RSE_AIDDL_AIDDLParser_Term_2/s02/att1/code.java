final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parseBasicTerm(db, freg);
    term = parseAssociationsAndReferences(term, db, freg);
    
    if (verbose) {
        System.out.println(term);
    }
    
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
            return parseCollectionOrAnonymous(db, freg);
        default:
            jj_la1[2] = jj_gen;
            jj_consume_token(-1);
            throw new ParseException();
    }
}

private Term parseCollectionOrAnonymous(Container db, FunctionRegistry freg) throws ParseException {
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
            jj_la1[1] = jj_gen;
            jj_consume_token(-1);
            throw new ParseException();
    }
}

private Term parseAssociationsAndReferences(Term term, Container db, FunctionRegistry freg) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }
    
    if (jj_2_4(2)) {
        return parseKeyValueAssociation(term, db, freg);
    }
    
    return parseReference(term, db, freg);
}

private Term parseKeyValueAssociation(Term term, Container db, FunctionRegistry freg) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReference(Term term, Container db, FunctionRegistry freg) throws ParseException {
    switch ((jj_ntk == -1) ? jj_ntk() : jj_ntk) {
        case REF:
            return parseReferenceWithOptionalAssociation(term, db, freg);
        default:
            jj_la1[4] = jj_gen;
            jj_consume_token(-1);
            throw new ParseException();
    }
}

private Term parseReferenceWithOptionalAssociation(Term term, Container db, FunctionRegistry freg) throws ParseException {
    jj_consume_token(REF);
    Term value = parseReferenceValue();
    Term resolvedModName = db.resolveModuleAlias(Parser.getCurrentModule(), value);
    
    Term result;
    if (resolvedModName != null) {
        result = Term.ref(term, value, resolvedModName);
    } else {
        result = Term.ref(term, value);
    }
    
    if (jj_2_3(2)) {
        jj_consume_token(ASSOC);
        Term assocValue = Term(db, freg);
        result = Term.keyVal(result, assocValue);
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
            jj_la1[3] = jj_gen;
            jj_consume_token(-1);
            throw new ParseException();
    }
}