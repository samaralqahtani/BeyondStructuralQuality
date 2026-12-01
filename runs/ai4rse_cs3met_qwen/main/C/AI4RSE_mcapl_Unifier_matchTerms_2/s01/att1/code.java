public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }
    
    return matchNonGroundTerms(t1g, t2g);
}

private boolean matchNonGroundTerms(Term t1g, Term t2g) {
    // Handle arithmetic expressions
    t2g = handleArithmeticExpression(t2g);
    
    // Handle variable case
    if (t2g.isVar()) {
        return handleVariableCase(t1g, (VarTerm) t2g);
    }
    
    // Handle non-variable cases
    return handleNonVariableCases(t1g, t2g);
}

private Term handleArithmeticExpression(Term t2g) {
    if (t2g.isArithExpr()) {
        Term clonedTerm = (Term) t2g.clone();
        clonedTerm.apply(this);
        return clonedTerm;
    }
    return t2g;
}

private boolean handleVariableCase(Term t1g, VarTerm t2gv) {
    Term t2vl = function.get(t2gv);
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matches(t1g, t2vl);
    } else {
        return setVarValue(t2gv, t1g);
    }
}

private boolean handleNonVariableCases(Term t1g, Term t2g) {
    // If either term is not a predicate, they must be equal
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }
    
    // Both terms are predicates - validate compatibility
    if (!arePredicatesCompatible(t1g, t2g)) {
        return false;
    }
    
    // Check structural equality
    return areStructurallyEqual((Predicate) t1g, (Predicate) t2g);
}

private boolean arePredicatesCompatible(Term t1g, Term t2g) {
    // Check literal negation compatibility
    if (!checkLiteralNegationCompatibility(t1g, t2g)) {
        return false;
    }
    
    // Check annotation compatibility
    return checkAnnotationCompatibility(t1g, t2g);
}

private boolean checkLiteralNegationCompatibility(Term t1g, Term t2g) {
    // Both literals with different negation
    if (t1g.isLiteral() && t2g.isLiteral() && 
        ((Literal)t1g).negated() != ((Literal)t2g).negated()) {
        return false;
    }
    
    // One literal negated, other not
    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated()) {
        return false;
    }
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated()) {
        return false;
    }
    
    return true;
}

private boolean checkAnnotationCompatibility(Term t1g, Term t2g) {
    // If first has annotations but second doesn't
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation)t1g).hasAnnot()) {
        return false;
    }
    
    // Check annotation compatibility when both have annotations
    if (t1g.hasAnnotation() && t2g.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1g;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2g;
        if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
            if (!pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this)) {
                return false;
            }
        }
    }
    
    return true;
}

private boolean areStructurallyEqual(Predicate t1s, Predicate t2s) {
    // Check arity
    if (!haveSameArity(t1s, t2s)) {
        return false;
    }
    
    // Check functor
    if (t1s.getFunctor() != null && 
        !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }
    
    // Check inner terms recursively
    return matchInnerTerms(t1s, t2s);
}

private boolean haveSameArity(Predicate t1s, Predicate t2s) {
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || 
        (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }
    return t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean matchInnerTerms(Predicate t1s, Predicate t2s) {
    final int termsSize = t1s.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!matches(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}