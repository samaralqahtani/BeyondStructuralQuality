public boolean matchTermsNG(Term t1g, Term t2g) {
    // if args are expressions, apply them and use their values
    if (t2g.isArithExpr()) {
        t2g = (Term) t2g.clone();
        t2g.apply(this);
    }

    // Handle variable cases
    if (t1g.isVar() && t2g.isVar()) {
        return handleBothVariables((VarTerm) t1g, (VarTerm) t2g);
    }

    if (t1g.isVar()) {
        return handleFirstVariable((VarTerm) t1g, t2g);
    }

    if (t2g.isVar()) {
        return handleSecondVariable(t1g, (VarTerm) t2g);
    }

    // Both terms are not variables
    return handleNonVariableTerms(t1g, t2g);
}

private boolean handleBothVariables(VarTerm t1gv, VarTerm t2gv) {
    Term t1vl = getValueIfNotCluster(function.get(t1gv));
    Term t2vl = getValueIfNotCluster(function.get(t2gv));

    if (t1vl != null && t2vl != null) {
        return matchesNG(t1vl, t2vl);
    }
    
    if (t1vl != null) {
        return false;
    }
    
    if (t2vl != null) {
        return matchesNG(t1gv, t2vl);
    }

    // both are var (not unnamedvar) with no value, like X=Y
    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        VarTerm t1c = (VarTerm) t1gv.clone();
        VarTerm t2c = (VarTerm) t2gv.clone();
        VarsCluster cluster = new VarsCluster(t1c, t2c, this);
        updateWithVarsCluster(cluster);
    }
    
    return true;
}

private boolean handleFirstVariable(VarTerm t1gv, Term t2g) {
    Term t1vl = function.get(t1gv);
    if (t1vl != null && !(t1vl instanceof VarsCluster)) {
        return t1vl.equals(t2g);
    }
    
    return false;
}

private boolean handleSecondVariable(Term t1g, VarTerm t2gv) {
    Term t2vl = function.get(t2gv);
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matchesNG(t1g, t2vl);
    }
    
    return setVarValue(t2gv, t1g);
}

private boolean handleNonVariableTerms(Term t1g, Term t2g) {
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    return handleStructuredTerms(t1g, t2g);
}

private boolean handleStructuredTerms(Term t1g, Term t2g) {
    if (!checkLiteralCompatibility(t1g, t2g)) {
        return false;
    }
    
    if (!checkAnnotationCompatibility(t1g, t2g)) {
        return false;
    }

    return unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private boolean checkLiteralCompatibility(Term t1g, Term t2g) {
    if (t1g.isLiteral() && t2g.isLiteral() && 
        ((Literal)t1g).negated() != ((Literal)t2g).negated()) {
        return false;
    }

    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated()) {
        return false;
    }
    
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated()) {
        return false;
    }
    
    return true;
}

private boolean checkAnnotationCompatibility(Term t1g, Term t2g) {
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation)t1g).hasAnnot()) {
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
    if (!checkArityCompatibility(t1s, t2s)) {
        return false;
    }

    if (t1s.getFunctor() != null && 
        !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }

    return unifyPredicateTerms(t1s, t2s);
}

private boolean checkArityCompatibility(Predicate t1s, Predicate t2s) {
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || 
        (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }
    
    return t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean unifyPredicateTerms(Predicate t1s, Predicate t2s) {
    final int termsSize = t1s.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!matchesNG(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}

private Term getValueIfNotCluster(Term term) {
    return (term instanceof VarsCluster) ? null : term;
}