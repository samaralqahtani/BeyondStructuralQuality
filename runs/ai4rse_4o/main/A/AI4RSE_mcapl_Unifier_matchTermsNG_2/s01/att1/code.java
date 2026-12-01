public boolean matchTermsNG(Term t1g, Term t2g) {
    t2g = evaluateArithmeticExpression(t2g);

    if (t1g.isVar() && t2g.isVar()) {
        return handleBothVars(t1g, t2g);
    }

    if (t1g.isVar()) {
        return handleSingleVar(t1g, t2g);
    }

    if (t2g.isVar()) {
        return handleSingleVar(t2g, t1g);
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

    return unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private Term evaluateArithmeticExpression(Term term) {
    if (term.isArithExpr()) {
        Term clonedTerm = (Term) term.clone();
        clonedTerm.apply(this);
        return clonedTerm;
    }
    return term;
}

private boolean handleBothVars(Term t1g, Term t2g) {
    VarTerm t1gv = (VarTerm) t1g;
    VarTerm t2gv = (VarTerm) t2g;

    Term t1vl = resolveVarValue(t1gv);
    Term t2vl = resolveVarValue(t2gv);

    if (t1vl != null && t2vl != null) {
        return matchesNG(t1vl, t2vl);
    }

    if (t1vl != null) {
        return false;
    }

    if (t2vl != null) {
        return matchesNG(t1gv, t2vl);
    }

    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        createVarsCluster(t1gv, t2gv);
    }

    return true;
}

private Term resolveVarValue(VarTerm var) {
    Term value = function.get(var);
    return (value instanceof VarsCluster) ? null : value;
}

private void createVarsCluster(VarTerm t1gv, VarTerm t2gv) {
    VarTerm t1c = (VarTerm) t1gv.clone();
    VarTerm t2c = (VarTerm) t2gv.clone();
    VarsCluster cluster = new VarsCluster(t1c, t2c, this);
    updateWithVarsCluster(cluster);
}

private boolean handleSingleVar(Term var, Term other) {
    VarTerm varTerm = (VarTerm) var;
    Term varValue = resolveVarValue(varTerm);

    if (varValue != null) {
        return matchesNG(varValue, other);
    }

    if (!other.hasVar(var)) {
        return false;
    }

    return setVarValue(varTerm, other);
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

private boolean unifyPredicates(Predicate t1s, Predicate t2s) {
    if (!validatePredicateStructure(t1s, t2s)) {
        return false;
    }

    return unifyInnerTerms(t1s, t2s);
}

private boolean validatePredicateStructure(Predicate t1s, Predicate t2s) {
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }

    if (t1s.getTermsSize() != t2s.getTermsSize()) {
        return false;
    }

    if (t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }

    return true;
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