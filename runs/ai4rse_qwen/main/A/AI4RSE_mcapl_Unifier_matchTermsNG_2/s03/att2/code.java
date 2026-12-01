public boolean matchTermsNG(Term t1g, Term t2g) {
    // Handle arithmetic expressions
    if (t2g.isArithExpr()) {
        t2g = processArithmeticExpression(t2g);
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

    // Handle non-variable cases
    return handleNonVariableTerms(t1g, t2g);
}

private Term processArithmeticExpression(Term t2g) {
    Term clonedTerm = (Term) t2g.clone();
    clonedTerm.apply(this);
    return clonedTerm;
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

    // Both variables have no values
    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        createAndRegisterVarsCluster(t1gv, t2gv);
    }
    
    return true;
}

private Term getValueIfNotCluster(Term term) {
    return (term instanceof VarsCluster) ? null : term;
}

private void createAndRegisterVarsCluster(VarTerm t1gv, VarTerm t2gv) {
    VarTerm t1c = (VarTerm) t1gv.clone();
    VarTerm t2c = (VarTerm) t2gv.clone();
    VarsCluster cluster = new VarsCluster(t1c, t2c, this);
    updateWithVarsCluster(cluster);
}

private boolean handleFirstVariable(VarTerm t1gv, Term t2g) {
    Term t1vl = function.get(t1gv);
    if (t1vl != null && !(t1vl instanceof VarsCluster)) {
        return t1vl.equals(t2g);
    }
    return !t2g.hasVar(t1gv);
}

private boolean handleSecondVariable(Term t1g, VarTerm t2gv) {
    Term t2vl = function.get(t2gv);
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matchesNG(t1g, t2vl);
    }
    return setVarValue(t2gv, t1g);
}

private boolean handleNonVariableTerms(Term t1g, Term t2g) {
    // If either term is not a predicate, they must be equal
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    // Validate literals and annotations
    if (!validateLiteralsAndAnnotations(t1g, t2g)) {
        return false;
    }

    // Unify predicate structures
    return unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private boolean validateLiteralsAndAnnotations(Term t1g, Term t2g) {
    // Check literal negation compatibility
    if (areBothLiteralsWithDifferentNegation(t1g, t2g)) {
        return false;
    }

    // Check mixed literal/non-literal compatibility
    if (isLiteralIncompatibleWithNonLiteral(t1g, t2g)) {
        return false;
    }

    // Check annotation compatibility
    if (hasIncompatibleAnnotations(t1g, t2g)) {
        return false;
    }

    return true;
}

private boolean areBothLiteralsWithDifferentNegation(Term t1g, Term t2g) {
    return t1g.isLiteral() && t2g.isLiteral() && 
           ((Literal) t1g).negated() != ((Literal) t2g).negated();
}

private boolean isLiteralIncompatibleWithNonLiteral(Term t1g, Term t2g) {
    return (t1g.isLiteral() && !t2g.isLiteral() && ((Literal) t1g).negated()) ||
           (t2g.isLiteral() && !t1g.isLiteral() && ((Literal) t2g).negated());
}

private boolean hasIncompatibleAnnotations(Term t1g, Term t2g) {
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation) t1g).hasAnnot()) {
        return true;
    }

    if (t1g.hasAnnotation() && t2g.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1g;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2g;
        if (pwa1.hasAnnot() && pwa2.hasAnnot() && 
            !pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this)) {
            return true;
        }
    }
    
    return false;
}

private boolean unifyPredicates(Predicate t1s, Predicate t2s) {
    // Check arity compatibility
    if (hasDifferentArities(t1s, t2s)) {
        return false;
    }

    // Check functor compatibility
    if (hasDifferentFunctors(t1s, t2s)) {
        return false;
    }

    // Unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean hasDifferentArities(Predicate t1s, Predicate t2s) {
    return (t1s.getTerms() == null && t2s.getTerms() != null) || 
           (t1s.getTerms() != null && t2s.getTerms() == null) ||
           t1s.getTermsSize() != t2s.getTermsSize();
}

private boolean hasDifferentFunctors(Predicate t1s, Predicate t2s) {
    return t1s.getFunctor() != null && 
           !t1s.getFunctor().equals(t2s.getFunctor());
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