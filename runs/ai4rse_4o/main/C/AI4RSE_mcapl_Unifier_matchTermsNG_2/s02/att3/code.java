public boolean matchTermsNG(Term t1g, Term t2g) {
    t2g = evaluateArithmeticExpression(t2g);

    if (t1g.isVar() && t2g.isVar()) {
        return handleBothVars((VarTerm) t1g, (VarTerm) t2g);
    }

    if (t1g.isVar()) {
        return handleSingleVar((VarTerm) t1g, t2g);
    }

    if (t2g.isVar()) {
        return handleSingleVar((VarTerm) t2g, t1g);
    }

    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    if (!validateLiteralCompatibility(t1g, t2g) || !validateAnnotations(t1g, t2g)) {
        return false;
    }

    return unifyStructures((Predicate) t1g, (Predicate) t2g);
}

private Term evaluateArithmeticExpression(Term term) {
    if (term.isArithExpr()) {
        Term clonedTerm = (Term) term.clone();
        clonedTerm.apply(this);
        return clonedTerm;
    }
    return term;
}

private boolean handleBothVars(VarTerm t1gv, VarTerm t2gv) {
    Term t1vl = getVariableValue(t1gv);
    Term t2vl = getVariableValue(t2gv);

    if (t1vl != null && t2vl != null) {
        return matchesNG(t1vl, t2vl);
    }

    if (t1vl != null) {
        return false;
    }

    if (t2vl != null) {
        return matchesNG(t1gv, t2vl);
    }

    return createVariableCluster(t1gv, t2gv);
}

private Term getVariableValue(VarTerm var) {
    Term value = function.get(var);
    return (value instanceof VarsCluster) ? null : value;
}

private boolean createVariableCluster(VarTerm t1gv, VarTerm t2gv) {
    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        VarsCluster cluster = new VarsCluster((VarTerm) t1gv.clone(), (VarTerm) t2gv.clone(), this);
        updateWithVarsCluster(cluster);
    }
    return true;
}

private boolean handleSingleVar(VarTerm var, Term other) {
    Term varValue = getVariableValue(var);

    if (varValue != null) {
        return varValue.equals(other);
    }

    if (!other.hasVar(var)) {
        return false;
    }

    return setVarValue(var, other);
}

private boolean validateLiteralCompatibility(Term t1g, Term t2g) {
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

private boolean validateAnnotations(Term t1g, Term t2g) {
    if (t1g.hasAnnotation() && !t2g.hasAnnotation()) {
        return !((PredicatewAnnotation) t1g).hasAnnot();
    }

    if (t1g.hasAnnotation() && t2g.hasAnnotation()) {
        return validateAnnotationCompatibility((PredicatewAnnotation) t1g, (PredicatewAnnotation) t2g);
    }

    return true;
}

private boolean validateAnnotationCompatibility(PredicatewAnnotation pwa1, PredicatewAnnotation pwa2) {
    if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
        return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
    }
    return true;
}

private boolean unifyStructures(Predicate t1s, Predicate t2s) {
    if (!validateStructureCompatibility(t1s, t2s)) {
        return false;
    }

    return unifyInnerTerms(t1s, t2s);
}

private boolean validateStructureCompatibility(Predicate t1s, Predicate t2s) {
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || 
        (t1s.getTerms() != null && t2s.getTerms() == null)) {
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
    int termsSize = t1s.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!matchesNG(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}