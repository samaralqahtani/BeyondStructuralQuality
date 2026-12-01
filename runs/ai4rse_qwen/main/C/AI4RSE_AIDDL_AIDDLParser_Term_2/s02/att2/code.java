final public Term Term(Container db, FunctionRegistry freg) throws ParseException {
    Term term = parseBasicTerm(db, freg);
    term = parseOptionalModifiers(db, freg, term);
    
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
            return parseContainerTerm(db, freg);
        default:
            jj_la1[2] = jj_gen;
            jj_consume_token(-1);
            throw new ParseException();
    }
}

private Term parseContainerTerm(Container db, FunctionRegistry freg) throws ParseException {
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

private Term parseOptionalModifiers(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (!jj_2_5(2)) {
        return term;
    }
    
    return parseModifierChain(db, freg, term);
}

private Term parseModifierChain(Container db, FunctionRegistry freg, Term term) throws ParseException {
    if (jj_2_4(2)) {
        return parseAssociationModifier(db, freg, term);
    }
    
    return parseReferenceModifier(db, freg, term);
}

private Term parseAssociationModifier(Container db, FunctionRegistry freg, Term term) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}

private Term parseReferenceModifier(Container db, FunctionRegistry freg, Term term) throws ParseException {
    switch ((jj_ntk == -1) ? jj_ntk() : jj_ntk) {
        case REF:
            return processReferenceWithOptionalAssociation(db, freg, term);
        default:
            jj_la1[4] = jj_gen;
            jj_consume_token(-1);
            throw new ParseException();
    }
}

private Term processReferenceWithOptionalAssociation(Container db, FunctionRegistry freg, Term term) throws ParseException {
    jj_consume_token(REF);
    Term value = parseReferenceTarget();
    Term result = createReferenceTerm(db, term, value);
    
    if (jj_2_3(2)) {
        result = appendAssociationToReference(db, freg, result);
    }
    
    return result;
}

private Term parseReferenceTarget() throws ParseException {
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

private Term createReferenceTerm(Container db, Term term, Term value) throws ParseException {
    Term resolvedModName = db.resolveModuleAlias(Parser.getCurrentModule(), value);
    return (resolvedModName != null) 
        ? Term.ref(term, value, resolvedModName) 
        : Term.ref(term, value);
}

private Term appendAssociationToReference(Container db, FunctionRegistry freg, Term term) throws ParseException {
    jj_consume_token(ASSOC);
    Term value = Term(db, freg);
    return Term.keyVal(term, value);
}