public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }

    t2g = handleArithmeticExpression(t2g);

    if (t2g.isVar()) {
        return handleVariableTerm(t1g, (VarTerm) t2g);
    }

    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    if (!validateLiteralCompatibility(t1g, t2g)) {
        return false;
    }

    if (!validateAnnotationCompatibility(t1g, t2g)) {
        return false;
    }

    return validatePredicateStructure((Predicate) t1g, (Predicate) t2g);
}

private Term handleArithmeticExpression(Term t2g) {
    if (t2g.isArithExpr()) {
        Term clonedTerm = (Term) t2g.clone();
        clonedTerm.apply(this);
        return clonedTerm;
    }
    return t2g;
}

private boolean handleVariableTerm(Term t1g, VarTerm t2gv) {
    Term t2vl = function.get(t2gv);
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matches(t1g, t2vl);
    }
    return setVarValue(t2gv, t1g);
}

private boolean validateLiteralCompatibility(Term t1g, Term t2g) {
    if (areBothLiterals(t1g, t2g)) {
        return ((Literal) t1g).negated() == ((Literal) t2g).negated();
    }

    if (isNegatedLiteralMismatch(t1g, t2g)) {
        return false;
    }

    return true;
}

private boolean areBothLiterals(Term t1g, Term t2g) {
    return t1g.isLiteral() && t2g.isLiteral();
}

private boolean isNegatedLiteralMismatch(Term t1g, Term t2g) {
    return (t1g.isLiteral() && !t2g.isLiteral() && ((Literal) t1g).negated()) ||
           (t2g.isLiteral() && !t1g.isLiteral() && ((Literal) t2g).negated());
}

private boolean validateAnnotationCompatibility(Term t1g, Term t2g) {
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && ((PredicatewAnnotation) t1g).hasAnnot()) {
        return false;
    }

    if (bothHaveAnnotations(t1g, t2g)) {
        return areAnnotationsCompatible((PredicatewAnnotation) t1g, (PredicatewAnnotation) t2g);
    }

    return true;
}

private boolean bothHaveAnnotations(Term t1g, Term t2g) {
    return t1g.hasAnnotation() && t2g.hasAnnotation();
}

private boolean areAnnotationsCompatible(PredicatewAnnotation pwa1, PredicatewAnnotation pwa2) {
    if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
        return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
    }
    return true;
}

private boolean validatePredicateStructure(Predicate t1s, Predicate t2s) {
    if (!hasMatchingArity(t1s, t2s)) {
        return false;
    }

    if (!hasMatchingFunctor(t1s, t2s)) {
        return false;
    }

    return unifyPredicateTerms(t1s, t2s);
}

private boolean hasMatchingArity(Predicate t1s, Predicate t2s) {
    return !(t1s.getTerms() == null ^ t2s.getTerms() == null) &&
           t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean hasMatchingFunctor(Predicate t1s, Predicate t2s) {
    return t1s.getFunctor() == null || t1s.getFunctor().equals(t2s.getFunctor());
}

private boolean unifyPredicateTerms(Predicate t1s, Predicate t2s) {
    for (int i = 0; i < t1s.getTermsSize(); i++) {
        if (!matches(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}