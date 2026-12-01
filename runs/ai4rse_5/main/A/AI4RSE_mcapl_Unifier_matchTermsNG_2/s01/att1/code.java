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
    return matchPredicates(first, second);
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
    Term firstValue = getConcreteValue(first);
    Term secondValue = getConcreteValue(second);

    if (firstValue != null && secondValue != null) {
        return matchesNG(firstValue, secondValue);
    }
    if (firstValue != null) {
        return false;
    }
    if (secondValue != null) {
        return matchesNG(first, secondValue);
    }

    clusterVariables(first, second);
    return true;
}

private Term getConcreteValue(VarTerm variable) {
    Term value = function.get(variable);
    return value instanceof VarsCluster ? null : value;
}

private void clusterVariables(VarTerm first, VarTerm second) {
    if (first.isUnnamedVar() || second.isUnnamedVar()) {
        return;
    }

    VarTerm firstClone = (VarTerm) first.clone();
    VarTerm secondClone = (VarTerm) second.clone();
    updateWithVarsCluster(new VarsCluster(firstClone, secondClone, this));
}

private boolean matchFirstVariable(VarTerm variable, Term term) {
    Term value = function.get(variable);

    if (value != null && !(value instanceof VarsCluster)) {
        return value.equals(term);
    }

    term.hasVar(variable);
    return false;
}

private boolean matchSecondVariable(Term term, VarTerm variable) {
    Term value = function.get(variable);

    if (value != null && !(value instanceof VarsCluster)) {
        return matchesNG(term, value);
    }

    return setVarValue(variable, term);
}

private boolean matchPredicates(Term first, Term second) {
    if (!haveCompatibleNegation(first, second)) {
        return false;
    }
    if (!haveCompatibleAnnotations(first, second)) {
        return false;
    }

    Predicate firstPredicate = (Predicate) first;
    Predicate secondPredicate = (Predicate) second;

    return haveCompatibleSignatures(firstPredicate, secondPredicate)
            && matchPredicateTerms(firstPredicate, secondPredicate);
}

private boolean haveCompatibleNegation(Term first, Term second) {
    boolean firstIsLiteral = first.isLiteral();
    boolean secondIsLiteral = second.isLiteral();

    if (firstIsLiteral && secondIsLiteral) {
        return ((Literal) first).negated() == ((Literal) second).negated();
    }
    if (firstIsLiteral && ((Literal) first).negated()) {
        return false;
    }
    return !secondIsLiteral || !((Literal) second).negated();
}

private boolean haveCompatibleAnnotations(Term first, Term second) {
    if (first.hasAnnotation() && !second.hasAnnotation()) {
        return !((PredicatewAnnotation) first).hasAnnot();
    }

    if (!first.hasAnnotation() || !second.hasAnnotation()) {
        return true;
    }

    PredicatewAnnotation firstAnnotated = (PredicatewAnnotation) first;
    PredicatewAnnotation secondAnnotated = (PredicatewAnnotation) second;

    if (!firstAnnotated.hasAnnot() || !secondAnnotated.hasAnnot()) {
        return true;
    }

    return firstAnnotated.getAnnot()
            .compatibleAnnotations(secondAnnotated.getAnnot(), this);
}

private boolean haveCompatibleSignatures(Predicate first, Predicate second) {
    if ((first.getTerms() == null) != (second.getTerms() == null)) {
        return false;
    }
    if (first.getTermsSize() != second.getTermsSize()) {
        return false;
    }

    return first.getFunctor() == null
            || first.getFunctor().equals(second.getFunctor());
}

private boolean matchPredicateTerms(Predicate first, Predicate second) {
    int termCount = first.getTermsSize();

    for (int i = 0; i < termCount; i++) {
        if (!matchesNG(first.getTerm(i), second.getTerm(i))) {
            return false;
        }
    }

    return true;
}