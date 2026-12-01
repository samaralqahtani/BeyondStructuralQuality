public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }

    t2g = processArithmeticExpression(t2g);

    if (t2g.isVar()) {
        return processVariableTerm(t1g, (VarTerm) t2g);
    }

    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    if (!areLiteralsCompatible(t1g, t2g)) {
        return false;
    }

    if (!areAnnotationsCompatible(t1g, t2g)) {
        return false;
    }

    return arePredicatesCompatible((Predicate) t1g, (Predicate) t2g);
}

private Term processArithmeticExpression(Term t2g) {
    if (t2g.isArithExpr()) {
        Term clonedTerm = (Term) t2g.clone();
        clonedTerm.apply(this);
        return clonedTerm;
    }
    return t2g;
}

private boolean processVariableTerm(Term t1g, VarTerm t2gv) {
    Term t2vl = function.get(t2gv);
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matches(t1g, t2vl);
    }
    return setVarValue(t2gv, t1g);
}

private boolean areLiteralsCompatible(Term t1g, Term t2g) {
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

private boolean areAnnotationsCompatible(Term t1g, Term t2g) {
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

private boolean arePredicatesCompatible(Predicate t1s, Predicate t2s) {
    return hasMatchingArity(t1s, t2s) && hasMatchingFunctor(t1s, t2s) && unifyPredicateTerms(t1s, t2s);
}

private boolean hasMatchingArity(Predicate t1s, Predicate t2s) {
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }
    return t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean hasMatchingFunctor(Predicate t1s, Predicate t2s) {
    return t1s.getFunctor() == null || t1s.getFunctor().equals(t2s.getFunctor());
}

private boolean unifyPredicateTerms(Predicate t1s, Predicate t2s) {
    final int termCount = t1s.getTermsSize();
    for (int i = 0; i < termCount; i++) {
        if (!matches(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}