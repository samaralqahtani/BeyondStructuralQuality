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

    return validateStructures((Predicate) t1g, (Predicate) t2g);
}

private Term evaluateArithmeticExpression(Term term) {
    if (term.isArithExpr()) {
        term = (Term) term.clone();
        term.apply(this);
    }
    return term;
}

private boolean handleBothVars(Term t1g, Term t2g) {
    VarTerm t1gv = (VarTerm) t1g;
    VarTerm t2gv = (VarTerm) t2g;

    Term t1vl = getResolvedValue(t1gv);
    Term t2vl = getResolvedValue(t2gv);

    if (t1vl != null && t2vl != null) {
        return matchesNG(t1vl, t2vl);
    }

    if (t1vl != null) {
        return false;
    }

    if (t2vl != null) {
        return matchesNG(t1gv, t2vl);
    }

    return handleUnboundVars(t1gv, t2gv);
}

private Term getResolvedValue(VarTerm var) {
    Term value = function.get(var);
    return (value instanceof VarsCluster) ? null : value;
}

private boolean handleUnboundVars(VarTerm t1gv, VarTerm t2gv) {
    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        VarsCluster cluster = new VarsCluster((VarTerm) t1gv.clone(), (VarTerm) t2gv.clone(), this);
        updateWithVarsCluster(cluster);
    }
    return true;
}

private boolean handleSingleVar(Term var, Term other) {
    VarTerm varTerm = (VarTerm) var;
    Term varValue = getResolvedValue(varTerm);

    if (varValue != null) {
        return varValue.equals(other);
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

    if (t1g.isLiteral() && ((Literal) t1g).negated()) {
        return false;
    }

    if (t2g.isLiteral() && ((Literal) t2g).negated()) {
        return false;
    }

    return true;
}

private boolean validateAnnotations(Term t1g, Term t2g) {
    if (t1g.hasAnnotation() && !t2g.hasAnnotation()) {
        return !((PredicatewAnnotation) t1g).hasAnnot();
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

private boolean validateStructures(Predicate t1s, Predicate t2s) {
    if (!validateArity(t1s, t2s) || !validateFunctor(t1s, t2s)) {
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
    int termsSize = t1s.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!matchesNG(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}