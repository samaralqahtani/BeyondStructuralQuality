public boolean matchTermsNG(Term first, Term second) {
    second = evaluateArithmeticExpression(second);

    if (first.isVar() && second.isVar()) {
        return matchVariables((VarTerm) first, (VarTerm) second);
    }
    if (first.isVar()) {
        return matchFirstVariable((VarTerm) first, second);
    }
    if (second.isVar()) {
        return matchSecondVariable(first, (VarTerm) second);
    }
    if (!first.isPredicate() || !second.isPredicate()) {
        return first.equals(second);
    }
    if (!haveCompatibleLiterals(first, second)
            || !haveCompatibleAnnotations(first, second)) {
        return false;
    }

    return matchPredicates((Predicate) first, (Predicate) second);
}

private Term evaluateArithmeticExpression(Term term) {
    if (!term.isArithExpr()) {
        return term;
    }

    Term evaluated = (Term) term.clone();
    evaluated.apply(this);
    return evaluated;
}

private boolean matchVariables(VarTerm first, VarTerm second) {
    Term firstValue = getNonClusterValue(first);
    Term secondValue = getNonClusterValue(second);

    if (firstValue != null && secondValue != null) {
        return matchesNG(firstValue, secondValue);
    }
    if (firstValue != null) {
        return false;
    }
    if (secondValue != null) {
        return matchesNG(first, secondValue);
    }

    createVariableCluster(first, second);
    return true;
}

private Term getNonClusterValue(VarTerm variable) {
    Term value = function.get(variable);
    return value instanceof VarsCluster ? null : value;
}

private void createVariableCluster(VarTerm first, VarTerm second) {
    if (first.isUnnamedVar() || second.isUnnamedVar()) {
        return;
    }

    VarTerm firstCopy = (VarTerm) first.clone();
    VarTerm secondCopy = (VarTerm) second.clone();
    updateWithVarsCluster(new VarsCluster(firstCopy, secondCopy, this));
}

private boolean matchFirstVariable(VarTerm variable, Term term) {
    Term value = getNonClusterValue(variable);
    return value != null && value.equals(term);
}

private boolean matchSecondVariable(Term term, VarTerm variable) {
    Term value = getNonClusterValue(variable);
    return value != null
            ? matchesNG(term, value)
            : setVarValue(variable, term);
}

private boolean haveCompatibleLiterals(Term first, Term second) {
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
    if (!first.hasAnnotation()) {
        return true;
    }

    PredicatewAnnotation firstPredicate = (PredicatewAnnotation) first;
    if (!second.hasAnnotation()) {
        return !firstPredicate.hasAnnot();
    }

    PredicatewAnnotation secondPredicate = (PredicatewAnnotation) second;
    if (!firstPredicate.hasAnnot() || !secondPredicate.hasAnnot()) {
        return true;
    }

    return firstPredicate.getAnnot()
            .compatibleAnnotations(secondPredicate.getAnnot(), this);
}

private boolean matchPredicates(Predicate first, Predicate second) {
    if (!haveCompatibleTermLists(first, second)
            || !haveCompatibleFunctors(first, second)) {
        return false;
    }

    for (int i = 0; i < first.getTermsSize(); i++) {
        if (!matchesNG(first.getTerm(i), second.getTerm(i))) {
            return false;
        }
    }
    return true;
}

private boolean haveCompatibleTermLists(Predicate first, Predicate second) {
    if ((first.getTerms() == null) != (second.getTerms() == null)) {
        return false;
    }
    return first.getTermsSize() == second.getTermsSize();
}

private boolean haveCompatibleFunctors(Predicate first, Predicate second) {
    return first.getFunctor() == null
            || first.getFunctor().equals(second.getFunctor());
}