public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }

    t2g = processArithmeticExpression(t2g);

    if (t2g.isVar()) {
        return handleVariableTerm(t1g, (VarTerm) t2g);
    }

    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    if (!areLiteralsCompatible(t1g, t2g) || !areAnnotationsCompatible(t1g, t2g)) {
        return false;
    }

    return comparePredicates((Predicate) t1g, (Predicate) t2g);
}

private Term processArithmeticExpression(Term term) {
    if (term.isArithExpr()) {
        Term clonedTerm = (Term) term.clone();
        clonedTerm.apply(this);
        return clonedTerm;
    }
    return term;
}

private boolean handleVariableTerm(Term t1g, VarTerm t2gv) {
    Term t2Value = function.get(t2gv);
    if (t2Value != null && !(t2Value instanceof VarsCluster)) {
        return matches(t1g, t2Value);
    }
    return setVarValue(t2gv, t1g);
}

private boolean areLiteralsCompatible(Term t1g, Term t2g) {
    if (t1g.isLiteral() && t2g.isLiteral()) {
        return ((Literal) t1g).negated() == ((Literal) t2g).negated();
    }

    if ((t1g.isLiteral() && ((Literal) t1g).negated()) || 
        (t2g.isLiteral() && ((Literal) t2g).negated())) {
        return false;
    }

    return true;
}

private boolean areAnnotationsCompatible(Term t1g, Term t2g) {
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && ((PredicatewAnnotation) t1g).hasAnnot()) {
        return false;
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

private boolean comparePredicates(Predicate t1s, Predicate t2s) {
    if (!isPredicateStructureValid(t1s, t2s)) {
        return false;
    }

    return unifyPredicateTerms(t1s, t2s);
}

private boolean isPredicateStructureValid(Predicate t1s, Predicate t2s) {
    if (areTermsNullMismatch(t1s, t2s) || t1s.getTermsSize() != t2s.getTermsSize()) {
        return false;
    }

    if (t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }

    return true;
}

private boolean areTermsNullMismatch(Predicate t1s, Predicate t2s) {
    return (t1s.getTerms() == null && t2s.getTerms() != null) || 
           (t1s.getTerms() != null && t2s.getTerms() == null);
}

private boolean unifyPredicateTerms(Predicate t1s, Predicate t2s) {
    for (int i = 0; i < t1s.getTermsSize(); i++) {
        if (!matches(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}