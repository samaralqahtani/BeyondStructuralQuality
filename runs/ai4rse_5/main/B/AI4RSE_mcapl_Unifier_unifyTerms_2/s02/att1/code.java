public boolean unifyTerms(Term t1, Term t2) {
    t1 = evaluateArithmeticTerm(t1);
    t2 = evaluateArithmeticTerm(t2);

    if (t1.isVar() && t2.isVar()) {
        return unifyVariables((VarTerm) t1, (VarTerm) t2);
    }
    if (t1.isVar()) {
        return unifyVariableWithTerm((VarTerm) t1, t2, true);
    }
    if (t2.isVar()) {
        return unifyVariableWithTerm((VarTerm) t2, t1, false);
    }
    if (!t1.isPredicate() || !t2.isPredicate()) {
        return unifyNonPredicates(t1, t2);
    }

    return unifyPredicates(t1, t2);
}

private Term evaluateArithmeticTerm(Term term) {
    if (!term.isArithExpr()) {
        return term;
    }

    Term evaluated = (Term) term.clone();
    evaluated.apply(this);
    return evaluated;
}

private boolean unifyVariables(VarTerm first, VarTerm second) {
    Term firstValue = getBoundValue(first);
    Term secondValue = getBoundValue(second);

    if (firstValue != null && secondValue != null) {
        return unifies(firstValue, secondValue);
    }
    if (firstValue != null) {
        return unifies(second, firstValue);
    }
    if (secondValue != null) {
        return unifies(first, secondValue);
    }

    if (!first.isUnnamedVar() && !second.isUnnamedVar()) {
        linkUnboundVariables(first, second);
    }
    return true;
}

private Term getBoundValue(VarTerm variable) {
    Term value = function.get(variable);
    return value instanceof VarsCluster ? null : value;
}

private void linkUnboundVariables(VarTerm first, VarTerm second) {
    VarTerm firstCopy = (VarTerm) first.clone();
    VarTerm secondCopy = (VarTerm) second.clone();

    if (vars_not_varclusters) {
        setVarValue(firstCopy, secondCopy);
        return;
    }

    updateWithVarsCluster(new VarsCluster(firstCopy, secondCopy, this));
}

private boolean unifyVariableWithTerm(
        VarTerm variable, Term term, boolean variableIsFirst) {
    Term value = getBoundValue(variable);

    if (value != null) {
        return variableIsFirst
                ? unifies(value, term)
                : unifies(value, term);
    }
    if (term.hasVar(variable)) {
        return false;
    }

    return setVarValue(variable, term);
}

private boolean unifyNonPredicates(Term first, Term second) {
    if (!(first instanceof VarTerm)) {
        return first.equals(second);
    }

    Term value = ((VarTerm) first).getValue();
    if (!(value instanceof VarsCluster)) {
        return first.equals(second);
    }

    VarsCluster cluster = (VarsCluster) value;
    if (second instanceof VarsCluster) {
        AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        return first.equals(second);
    }
    if (cluster.hasValue()) {
        return cluster.equals(second);
    }

    cluster.setValue(second);
    compose(cluster.getVarUnifier());
    return true;
}

private boolean unifyPredicates(Term first, Term second) {
    if (!haveCompatibleNegation(first, second)) {
        return false;
    }
    if (!haveCompatibleAnnotations(first, second)) {
        return false;
    }

    Predicate firstPredicate = (Predicate) first;
    Predicate secondPredicate = (Predicate) second;

    if (!haveCompatibleSignatures(firstPredicate, secondPredicate)) {
        return false;
    }

    return unifyPredicateTerms(firstPredicate, secondPredicate);
}

private boolean haveCompatibleNegation(Term first, Term second) {
    boolean firstIsLiteral = first.isLiteral();
    boolean secondIsLiteral = second.isLiteral();

    if (firstIsLiteral && secondIsLiteral) {
        return ((Literal) first).negated() == ((Literal) second).negated();
    }
    if (firstIsLiteral) {
        return !((Literal) first).negated();
    }
    if (secondIsLiteral) {
        return !((Literal) second).negated();
    }

    return true;
}

private boolean haveCompatibleAnnotations(Term first, Term second) {
    if (first.hasAnnotation() && !second.hasAnnotation()) {
        return !((PredicatewAnnotation) first).hasAnnot();
    }
    if (!first.hasAnnotation() || !second.hasAnnotation()) {
        return true;
    }

    PredicatewAnnotation firstPredicate = (PredicatewAnnotation) first;
    PredicatewAnnotation secondPredicate = (PredicatewAnnotation) second;

    if (!firstPredicate.hasAnnot() || !secondPredicate.hasAnnot()) {
        return true;
    }

    return firstPredicate.getAnnot()
            .compatibleAnnotations(secondPredicate.getAnnot(), this);
}

private boolean haveCompatibleSignatures(
        Predicate first, Predicate second) {
    boolean firstHasTerms = first.getTerms() != null;
    boolean secondHasTerms = second.getTerms() != null;

    if (firstHasTerms != secondHasTerms) {
        return false;
    }
    if (first.getTermsSize() != second.getTermsSize()) {
        return false;
    }

    return first.getFunctor() == null
            || first.getFunctor().equals(second.getFunctor());
}

private boolean unifyPredicateTerms(Predicate first, Predicate second) {
    for (int i = 0; i < first.getTermsSize(); i++) {
        if (!unifies(first.getTerm(i), second.getTerm(i))) {
            return false;
        }
    }
    return true;
}