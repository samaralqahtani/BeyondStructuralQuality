public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }
    
    // if args are expressions, apply them and use their values
    if (t2g.isArithExpr()) {
        t2g = (Term) t2g.clone();
        t2g.apply(this);
    }

    // t2 is var that doesn't occur in t1
    if (t2g.isVar()) {
        return handleVarCase(t1g, (VarTerm) t2g);
    }

    // both terms are not vars
    return handleNonVarCases(t1g, t2g);
}

private boolean handleVarCase(Term t1g, VarTerm t2gv) {
    Term t2vl = function.get(t2gv);
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matches(t1g, t2vl);
    } else {
        return setVarValue(t2gv, t1g);
    }
}

private boolean handleNonVarCases(Term t1g, Term t2g) {
    // if any of the terms is not a structure (is a number or a
    // string), they must be equal
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    // both terms are structures
    return unifyStructures(t1g, t2g);
}

private boolean unifyStructures(Term t1g, Term t2g) {
    if (!checkLiteralCompatibility(t1g, t2g)) {
        return false;
    }
    
    if (!checkAnnotationCompatibility(t1g, t2g)) {
        return false;
    }
    
    return unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private boolean checkLiteralCompatibility(Term t1g, Term t2g) {
    // if both terms are literal, they must have the same negated
    if (t1g.isLiteral() && t2g.isLiteral() && 
        (((Literal)t1g).negated() != ((Literal)t2g).negated())) {
        return false;
    }
    
    // if one term is literal and the other not, the literal should not be negated
    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated()) {
        return false;
    }
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated()) {
        return false;
    }
    
    return true;
}

private boolean checkAnnotationCompatibility(Term t1g, Term t2g) {
    // if the first term is a predicate and the second not, the first should not have annots 
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        (t1g instanceof PredicatewAnnotation) && 
        ((PredicatewAnnotation)t1g).hasAnnot()) {
        return false;
    }
    
    // if both are predicates, the first's annots must be compatible with the second's annots
    if (t1g.hasAnnotation() && t2g.hasAnnotation() && 
        (t1g instanceof PredicatewAnnotation) && (t2g instanceof PredicatewAnnotation)) {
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

private boolean unifyPredicates(Predicate t1s, Predicate t2s) {
    // different arities
    if (!haveSameArity(t1s, t2s)) {
        return false;
    }
    
    // different functor
    if (t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }

    // unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean haveSameArity(Predicate t1s, Predicate t2s) {
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || 
        (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }
    return t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    // do not use iterator! (see ListTermImpl class)
    final int ts = t1s.getTermsSize();
    for (int i = 0; i < ts; i++) {
        if (!matches(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}