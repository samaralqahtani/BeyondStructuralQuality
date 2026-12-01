public boolean matchTermsNG(Term t1g, Term t2g) {
    t2g = processArithmeticExpression(t2g);
    
    if (t1g.isVar() && t2g.isVar()) {
        return handleBothVariables((VarTerm) t1g, (VarTerm) t2g);
    }
    
    if (t1g.isVar()) {
        return handleFirstVariable((VarTerm) t1g, t2g);
    }
    
    if (t2g.isVar()) {
        return handleSecondVariable(t1g, (VarTerm) t2g);
    }
    
    return handleNonVariables(t1g, t2g);
}

private Term processArithmeticExpression(Term term) {
    if (term.isArithExpr()) {
        Term clonedTerm = (Term) term.clone();
        clonedTerm.apply(this);
        return clonedTerm;
    }
    return term;
}

private boolean handleBothVariables(VarTerm t1gv, VarTerm t2gv) {
    Term t1vl = getVariableValue(t1gv);
    Term t2vl = getVariableValue(t2gv);
    
    if (t1vl != null && t2vl != null) {
        return matchesNG(t1vl, t2vl);
    }
    
    if (t1vl != null) {
        return false;
    }
    
    if (t2vl != null) {
        return matchesNG(t1gv, t2vl);
    }
    
    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        createAndRegisterVarsCluster(t1gv, t2gv);
    }
    
    return true;
}

private Term getVariableValue(VarTerm var) {
    Term value = function.get(var);
    return (value instanceof VarsCluster) ? null : value;
}

private void createAndRegisterVarsCluster(VarTerm t1, VarTerm t2) {
    VarTerm t1c = (VarTerm) t1.clone();
    VarTerm t2c = (VarTerm) t2.clone();
    VarsCluster cluster = new VarsCluster(t1c, t2c, this);
    updateWithVarsCluster(cluster);
}

private boolean handleFirstVariable(VarTerm t1gv, Term t2g) {
    Term t1vl = getVariableValue(t1gv);
    if (t1vl != null && !(t1vl instanceof VarsCluster)) {
        return t1vl.equals(t2g);
    }
    return !t2g.hasVar(t1gv);
}

private boolean handleSecondVariable(Term t1g, VarTerm t2gv) {
    Term t2vl = getVariableValue(t2gv);
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matchesNG(t1g, t2vl);
    }
    return setVarValue(t2gv, t1g);
}

private boolean handleNonVariables(Term t1g, Term t2g) {
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }
    
    if (!validateLiteralsCompatibility(t1g, t2g)) {
        return false;
    }
    
    if (!validateAnnotationsCompatibility(t1g, t2g)) {
        return false;
    }
    
    return unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private boolean validateLiteralsCompatibility(Term t1g, Term t2g) {
    if (t1g.isLiteral() && t2g.isLiteral() && 
        ((Literal) t1g).negated() != ((Literal) t2g).negated()) {
        return false;
    }
    
    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal) t1g).negated()) {
        return false;
    }
    
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal) t2g).negated()) {
        return false;
    }
    
    return true;
}

private boolean validateAnnotationsCompatibility(Term t1g, Term t2g) {
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation) t1g).hasAnnot()) {
        return false;
    }
    
    if (t1g.hasAnnotation() && t2g.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1g;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2g;
        if (pwa1.hasAnnot() && pwa2.hasAnnot() && 
            !pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this)) {
            return false;
        }
    }
    
    return true;
}

private boolean unifyPredicates(Predicate t1s, Predicate t2s) {
    if (!haveCompatibleTerms(t1s, t2s)) {
        return false;
    }
    
    if (!haveSameFunctor(t1s, t2s)) {
        return false;
    }
    
    return unifyInnerTerms(t1s, t2s);
}

private boolean haveCompatibleTerms(Predicate t1s, Predicate t2s) {
    boolean t1HasTerms = t1s.getTerms() != null;
    boolean t2HasTerms = t2s.getTerms() != null;
    
    if (t1HasTerms != t2HasTerms) {
        return false;
    }
    
    return t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean haveSameFunctor(Predicate t1s, Predicate t2s) {
    return t1s.getFunctor() == null || t1s.getFunctor().equals(t2s.getFunctor());
}

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    final int termsSize = t1s.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!matchesNG(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}