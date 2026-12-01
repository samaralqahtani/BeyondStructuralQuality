public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }

    // Handle arithmetic expressions
    if (t2g.isArithExpr()) {
        t2g = (Term) t2g.clone();
        t2g.apply(this);
    }

    // Handle variable case
    if (t2g.isVar()) {
        return handleVariableCase((VarTerm) t2g, t1g);
    }

    // Handle non-variable cases
    return handleNonVariableCases(t1g, t2g);
}

private boolean handleVariableCase(VarTerm t2gv, Term t1g) {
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
    if (!validatePredicateCompatibility(t1g, t2g)) {
        return false;
    }

    // Unify inner terms
    return unifyInnerTerms((Predicate) t1g, (Predicate) t2g);
}

private boolean validatePredicateCompatibility(Term t1g, Term t2g) {
    return checkNegationCompatibility(t1g, t2g) &&
           checkAnnotationCompatibility(t1g, t2g);
}

private boolean checkNegationCompatibility(Term t1g, Term t2g) {
    // Check literal negation compatibility
    if (t1g.isLiteral() && t2g.isLiteral() && 
        ((Literal)t1g).negated() != ((Literal)t2g).negated()) {
        return false;
    }

    // Check literal vs non-literal compatibility
    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated()) {
        return false;
    }
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated()) {
        return false;
    }
    
    return true;
}

private boolean checkAnnotationCompatibility(Term t1g, Term t2g) {
    // Check annotation compatibility
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation)t1g).hasAnnot()) {
        return false;
    }

    // Check predicate annotation compatibility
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

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    // Check arity compatibility
    if (!haveSameArity(t1s, t2s)) {
        return false;
    }

    // Check functor compatibility
    if (t1s.getFunctor() != null && 
        !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }

    // Unify each term pair
    return unifyTermPairs(t1s, t2s);
}

private boolean haveSameArity(Predicate t1s, Predicate t2s) {
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || 
        (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }
    return t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean unifyTermPairs(Predicate t1s, Predicate t2s) {
    final int ts = t1s.getTermsSize();
    for (int i = 0; i < ts; i++) {
        if (!matches(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}