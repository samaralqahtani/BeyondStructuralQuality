public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }

    if (t2g.isArithExpr()) {
        t2g = (Term) t2g.clone();
        t2g.apply(this);
    }

    if (t2g.isVar()) {
        return handleVariableCase(t1g, (VarTerm) t2g);
    }

    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    return unifyStructures(t1g, t2g);
}

private boolean handleVariableCase(Term t1g, VarTerm t2gv) {
    Term t2vl = function.get(t2gv);
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matches(t1g, t2vl);
    } else {
        return setVarValue(t2gv, t1g);
    }
}

private boolean unifyStructures(Term t1g, Term t2g) {
    return checkLiteralConditions(t1g, t2g) && 
           checkAnnotationConditions(t1g, t2g) && 
           unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private boolean checkLiteralConditions(Term t1g, Term t2g) {
    if (t1g.isLiteral() && t2g.isLiteral()) {
        return ((Literal) t1g).negated() == ((Literal) t2g).negated();
    }
    
    if (t1g.isLiteral() && !t2g.isLiteral()) {
        return !((Literal) t1g).negated();
    }
    
    if (t2g.isLiteral() && !t1g.isLiteral()) {
        return !((Literal) t2g).negated();
    }
    
    return true;
}

private boolean checkAnnotationConditions(Term t1g, Term t2g) {
    if (t1g.hasAnnotation() && !t2g.hasAnnotation()) {
        return !((PredicatewAnnotation) t1g).hasAnnot();
    }
    
    if (t1g.hasAnnotation() && t2g.hasAnnotation()) {
        return checkAnnotationCompatibility((PredicatewAnnotation) t1g, (PredicatewAnnotation) t2g);
    }
    
    return true;
}

private boolean checkAnnotationCompatibility(PredicatewAnnotation pwa1, PredicatewAnnotation pwa2) {
    if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
        return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
    }
    return true;
}

private boolean unifyPredicates(Predicate t1s, Predicate t2s) {
    return !hasDifferentArity(t1s, t2s) && 
           !hasDifferentFunctor(t1s, t2s) && 
           unifyInnerTerms(t1s, t2s);
}

private boolean hasDifferentArity(Predicate t1s, Predicate t2s) {
    return (t1s.getTerms() == null && t2s.getTerms() != null) ||
           (t1s.getTerms() != null && t2s.getTerms() == null) ||
           t1s.getTermsSize() != t2s.getTermsSize();
}

private boolean hasDifferentFunctor(Predicate t1s, Predicate t2s) {
    return t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor());
}

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    final int ts = t1s.getTermsSize();
    for (int i = 0; i < ts; i++) {
        if (!matches(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}