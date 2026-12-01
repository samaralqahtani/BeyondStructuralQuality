public boolean unifyTerms(Term t1g, Term t2g) {
    t1g = processArithmeticExpression(t1g);
    t2g = processArithmeticExpression(t2g);

    if (t1g.isVar() && t2g.isVar()) {
        return unifyVariables((VarTerm) t1g, (VarTerm) t2g);
    }

    if (t1g.isVar() || t2g.isVar()) {
        return unifyVariableWithTerm(t1g, t2g);
    }

    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return unifyNonPredicateTerms(t1g, t2g);
    }

    return unifyStructures((Predicate) t1g, (Predicate) t2g);
}

private Term processArithmeticExpression(Term term) {
    if (term.isArithExpr()) {
        term = (Term) term.clone();
        term.apply(this);
    }
    return term;
}

private boolean unifyVariables(VarTerm t1gv, VarTerm t2gv) {
    Term t1vl = getVariableValue(t1gv);
    Term t2vl = getVariableValue(t2gv);

    if (t1vl != null && t2vl != null) {
        return unifies(t1vl, t2vl);
    }
    if (t1vl != null) {
        return unifies(t2gv, t1vl);
    }
    if (t2vl != null) {
        return unifies(t1gv, t2vl);
    }

    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        handleVariableClustering(t1gv, t2gv);
    }
    return true;
}

private Term getVariableValue(VarTerm var) {
    Term value = function.get(var);
    return (value instanceof VarsCluster) ? null : value;
}

private void handleVariableClustering(VarTerm t1gv, VarTerm t2gv) {
    VarTerm t1c = (VarTerm) t1gv.clone();
    VarTerm t2c = (VarTerm) t2gv.clone();
    if (!vars_not_varclusters) {
        VarsCluster cluster = new VarsCluster(t1c, t2c, this);
        updateWithVarsCluster(cluster);
    } else {
        setVarValue(t1c, t2c);
    }
}

private boolean unifyVariableWithTerm(Term varOrTerm, Term otherTerm) {
    VarTerm var = varOrTerm.isVar() ? (VarTerm) varOrTerm : (VarTerm) otherTerm;
    Term term = varOrTerm.isVar() ? otherTerm : varOrTerm;

    Term varValue = getVariableValue(var);
    if (varValue != null) {
        return unifies(varValue, term);
    }
    if (!term.hasVar(var)) {
        return setVarValue(var, term);
    }
    return false;
}

private boolean unifyNonPredicateTerms(Term t1g, Term t2g) {
    if (t1g instanceof VarTerm && ((VarTerm) t1g).getValue() instanceof VarsCluster) {
        return handleVarsCluster((VarTerm) t1g, t2g);
    }
    return t1g.equals(t2g);
}

private boolean handleVarsCluster(VarTerm var, Term term) {
    VarsCluster cluster = (VarsCluster) var.getValue();
    if (term instanceof VarsCluster) {
        AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        return false;
    }
    if (cluster.hasValue()) {
        return cluster.equals(term);
    }
    cluster.setValue(term);
    compose(cluster.getVarUnifier());
    return true;
}

private boolean unifyStructures(Predicate t1s, Predicate t2s) {
    if (!validateLiteralCompatibility(t1s, t2s) || !validateAnnotations(t1s, t2s)) {
        return false;
    }

    if (!validateStructureCompatibility(t1s, t2s)) {
        return false;
    }

    return unifyInnerTerms(t1s, t2s);
}

private boolean validateLiteralCompatibility(Term t1g, Term t2g) {
    if (t1g.isLiteral() && t2g.isLiteral() && ((Literal) t1g).negated() != ((Literal) t2g).negated()) {
        return false;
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
        if (pwa1.hasAnnot() && pwa2.hasAnnot() && !pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this)) {
            return false;
        }
    }
    return true;
}

private boolean validateStructureCompatibility(Predicate t1s, Predicate t2s) {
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
    final int ts = t1s.getTermsSize();
    for (int i = 0; i < ts; i++) {
        if (!unifies(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}