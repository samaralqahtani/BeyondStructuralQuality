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

    if (!validateAnnotations(t1g, t2g)) {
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
    if (t1g.isLiteral() && t2g.isLiteral()) {
        return ((Literal) t1g).negated() == ((Literal) t2g).negated();
    }

    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal) t1g).negated()) {
        return false;
    }

    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal) t2g).negated()) {
        return false;
    }

    return true;
}

private boolean validateAnnotations(Term t1g, Term t2g) {
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && ((PredicatewAnnotation) t1g).hasAnnot()) {
        return false;
    }

    if (t1g.hasAnnotation() && t2g.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1g;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2g;

        if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
            return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
        }
    }

    return true;
}

private boolean validatePredicateStructure(Predicate t1s, Predicate t2s) {
    if (!validateArity(t1s, t2s)) {
        return false;
    }

    if (!validateFunctor(t1s, t2s)) {
        return false;
    }

    return unifyInnerTerms(t1s, t2s);
}

private boolean validateArity(Predicate t1s, Predicate t2s) {
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || 
        (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }

    return t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean validateFunctor(Predicate t1s, Predicate t2s) {
    return t1s.getFunctor() == null || t1s.getFunctor().equals(t2s.getFunctor());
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