public boolean unifyTerms(Term t1g, Term t2g) {
    t1g = processArithmeticExpression(t1g);
    t2g = processArithmeticExpression(t2g);

    if (t1g.isVar() && t2g.isVar()) {
        return handleVariableUnification((VarTerm) t1g, (VarTerm) t2g);
    }

    if (t1g.isVar()) {
        return unifyVariableWithTerm((VarTerm) t1g, t2g);
    }

    if (t2g.isVar()) {
        return unifyVariableWithTerm((VarTerm) t2g, t1g);
    }

    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return unifyNonPredicateTerms(t1g, t2g);
    }

    if (!validateLiteralProperties(t1g, t2g) || !validateAnnotations(t1g, t2g)) {
        return false;
    }

    return unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private Term processArithmeticExpression(Term term) {
    if (term.isArithExpr()) {
        Term clonedTerm = (Term) term.clone();
        clonedTerm.apply(this);
        return clonedTerm;
    }
    return term;
}

private boolean handleVariableUnification(VarTerm t1, VarTerm t2) {
    Term t1Value = resolveVariableValue(t1);
    Term t2Value = resolveVariableValue(t2);

    if (t1Value != null && t2Value != null) {
        return unifies(t1Value, t2Value);
    }

    if (t1Value != null) {
        return unifies(t2, t1Value);
    }

    if (t2Value != null) {
        return unifies(t1, t2Value);
    }

    if (!t1.isUnnamedVar() && !t2.isUnnamedVar()) {
        clusterVariables(t1, t2);
    }

    return true;
}

private Term resolveVariableValue(VarTerm var) {
    Term value = function.get(var);
    return (value instanceof VarsCluster) ? null : value;
}

private void clusterVariables(VarTerm t1, VarTerm t2) {
    VarTerm t1Clone = (VarTerm) t1.clone();
    VarTerm t2Clone = (VarTerm) t2.clone();
    if (!vars_not_varclusters) {
        VarsCluster cluster = new VarsCluster(t1Clone, t2Clone, this);
        updateWithVarsCluster(cluster);
    } else {
        setVarValue(t1Clone, t2Clone);
    }
}

private boolean unifyVariableWithTerm(VarTerm var, Term term) {
    Term varValue = resolveVariableValue(var);

    if (varValue != null) {
        return unifies(varValue, term);
    }

    if (!term.hasVar(var)) {
        return setVarValue(var, term);
    }

    return false;
}

private boolean unifyNonPredicateTerms(Term t1, Term t2) {
    if (t1 instanceof VarTerm && ((VarTerm) t1).getValue() instanceof VarsCluster) {
        VarsCluster cluster = (VarsCluster) ((VarTerm) t1).getValue();
        return unifyClusterWithTerm(cluster, t2);
    }
    return t1.equals(t2);
}

private boolean unifyClusterWithTerm(VarsCluster cluster, Term term) {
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

private boolean validateLiteralProperties(Term t1, Term t2) {
    if (t1.isLiteral() && t2.isLiteral() && ((Literal) t1).negated() != ((Literal) t2).negated()) {
        return false;
    }

    if ((t1.isLiteral() && !t2.isLiteral() && ((Literal) t1).negated()) ||
        (t2.isLiteral() && !t1.isLiteral() && ((Literal) t2).negated())) {
        return false;
    }

    return true;
}

private boolean validateAnnotations(Term t1, Term t2) {
    if (t1.hasAnnotation() && !t2.hasAnnotation() && ((PredicatewAnnotation) t1).hasAnnot()) {
        return false;
    }

    if (t1.hasAnnotation() && t2.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2;
        if (pwa1.hasAnnot() && pwa2.hasAnnot() &&
            !pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this)) {
            return false;
        }
    }

    return true;
}

private boolean unifyPredicates(Predicate t1, Predicate t2) {
    if (!checkArityCompatibility(t1, t2) || !checkFunctorCompatibility(t1, t2)) {
        return false;
    }

    return unifyPredicateTerms(t1, t2);
}

private boolean checkArityCompatibility(Predicate t1, Predicate t2) {
    if ((t1.getTerms() == null && t2.getTerms() != null) || 
        (t1.getTerms() != null && t2.getTerms() == null)) {
        return false;
    }
    return t1.getTermsSize() == t2.getTermsSize();
}

private boolean checkFunctorCompatibility(Predicate t1, Predicate t2) {
    return t1.getFunctor() == null || t1.getFunctor().equals(t2.getFunctor());
}

private boolean unifyPredicateTerms(Predicate t1, Predicate t2) {
    final int termCount = t1.getTermsSize();
    for (int i = 0; i < termCount; i++) {
        if (!unifies(t1.getTerm(i), t2.getTerm(i))) {
            return false;
        }
    }
    return true;
}