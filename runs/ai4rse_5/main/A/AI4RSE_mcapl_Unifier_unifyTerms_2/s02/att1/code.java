public boolean unifyTerms(Term first, Term second) {
    first = evaluateArithmeticExpression(first);
    second = evaluateArithmeticExpression(second);

    if (first.isVar() && second.isVar()) {
        return unifyVariables((VarTerm) first, (VarTerm) second);
    }
    if (first.isVar()) {
        return unifyVariable((VarTerm) first, second);
    }
    if (second.isVar()) {
        return unifyVariable((VarTerm) second, first);
    }
    if (!first.isPredicate() || !second.isPredicate()) {
        return unifyNonPredicates(first, second);
    }

    return unifyPredicates(first, second);
}

private Term evaluateArithmeticExpression(Term term) {
    if (!term.isArithExpr()) {
        return term;
    }

    Term evaluated = (Term) term.clone();
    evaluated.apply(this);
    return evaluated;
}

private boolean unifyVariables(VarTerm first, VarTerm second) {
    Term firstValue = getConcreteValue(first);
    Term secondValue = getConcreteValue(second);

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
        linkVariables(first, second);
    }
    return true;
}

private boolean unifyVariable(VarTerm variable, Term term) {
    Term value = getConcreteValue(variable);

    if (value != null) {
        return unifies(value, term);
    }
    if (term.hasVar(variable)) {
        return false;
    }

    return setVarValue(variable, term);
}

private Term getConcreteValue(VarTerm variable) {
    Term value = function.get(variable);
    return value instanceof VarsCluster ? null : value;
}

private void linkVariables(VarTerm first, VarTerm second) {
    VarTerm firstCopy = (VarTerm) first.clone();
    VarTerm secondCopy = (VarTerm) second.clone();

    if (vars_not_varclusters) {
        setVarValue(firstCopy, secondCopy);
        return;
    }

    VarsCluster cluster = new VarsCluster(firstCopy, secondCopy, this);
    updateWithVarsCluster(cluster);
}

private boolean unifyNonPredicates(Term first, Term second) {
    VarsCluster cluster = getVariableCluster(first);

    if (cluster == null) {
        return first.equals(second);
    }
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

private VarsCluster getVariableCluster(Term term) {
    if (!(term instanceof VarTerm)) {
        return null;
    }

    Term value = ((VarTerm) term).getValue();
    return value instanceof VarsCluster ? (VarsCluster) value : null;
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

private boolean haveCompatibleSignatures(Predicate first, Predicate second) {
    if (hasMismatchedTermStorage(first, second)) {
        return false;
    }
    if (first.getTermsSize() != second.getTermsSize()) {
        return false;
    }

    return first.getFunctor() == null
            || first.getFunctor().equals(second.getFunctor());
}

private boolean hasMismatchedTermStorage(Predicate first, Predicate second) {
    return (first.getTerms() == null) != (second.getTerms() == null);
}

private boolean unifyPredicateTerms(Predicate first, Predicate second) {
    int termCount = first.getTermsSize();

    // Do not use iterators; ListTermImpl requires indexed access here.
    for (int i = 0; i < termCount; i++) {
        if (!unifies(first.getTerm(i), second.getTerm(i))) {
            return false;
        }
    }

    return true;
}