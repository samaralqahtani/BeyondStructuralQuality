public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }

    // Handle arithmetic expressions
    if (t2g.isArithExpr()) {
        t2g = handleArithmeticExpression(t2g);
    }

    // Handle variable case
    if (t2g.isVar()) {
        return handleVariableCase(t1g, (VarTerm) t2g);
    }

    // Handle non-variable cases
    return handleNonVariableCases(t1g, t2g);
}

private Term handleArithmeticExpression(Term t2g) {
    Term clonedTerm = (Term) t2g.clone();
    clonedTerm.apply(this);
    return clonedTerm;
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

    // Validate literals and predicates
    if (!validateLiteralsCompatibility(t1g, t2g)) {
        return false;
    }

    // Validate annotations
    if (!validateAnnotationsCompatibility(t1g, t2g)) {
        return false;
    }

    return unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private boolean validateLiteralsCompatibility(Term t1g, Term t2g) {
    // Both literals - check negation compatibility
    if (t1g.isLiteral() && t2g.isLiteral()) {
        return ((Literal)t1g).negated() == ((Literal)t2g).negated();
    }

    // Mixed literal/non-literal cases
    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated()) {
        return false;
    }
    
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated()) {
        return false;
    }

    return true;
}

private boolean validateAnnotationsCompatibility(Term t1g, Term t2g) {
    // First term has annotations but second doesn't
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation)t1g).hasAnnot()) {
        return false;
    }

    // Both have annotations - check compatibility
    if (t1g.hasAnnotation() && t2g.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1g;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2g;
        if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
            return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
        }
    }

    return true;
}

private boolean unifyPredicates(Predicate t1s, Predicate t2s) {
    // Check arity compatibility
    if (hasIncompatibleArity(t1s, t2s)) {
        return false;
    }

    // Check functor compatibility
    if (t1s.getFunctor() != null && 
        !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }

    // Unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean hasIncompatibleArity(Predicate t1s, Predicate t2s) {
    return (t1s.getTerms() == null && t2s.getTerms() != null) || 
           (t1s.getTerms() != null && t2s.getTerms() == null) ||
           (t1s.getTermsSize() != t2s.getTermsSize());
}

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    final int termsSize = t1s.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!matches(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}