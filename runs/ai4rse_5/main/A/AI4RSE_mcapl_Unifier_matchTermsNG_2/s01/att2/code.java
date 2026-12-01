public boolean matchTermsNG(Term first, Term second) {
    Term evaluatedSecond = evaluateArithmeticExpression(second);

    if (first.isVar()) {
        return evaluatedSecond.isVar()
                ? matchVariables((VarTerm) first, (VarTerm) evaluatedSecond)
                : matchFirstVariable((VarTerm) first, evaluatedSecond);
    }

    if (evaluatedSecond.isVar()) {
        return matchSecondVariable(first, (VarTerm) evaluatedSecond);
    }

    if (!first.isPredicate()) {
        return first.equals(evaluatedSecond);
    }

    if (!evaluatedSecond.isPredicate()) {
        return first.equals(evaluatedSecond);
    }

    return matchPredicates(first, evaluatedSecond);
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

    if (firstValue != null) {
        return secondValue != null && matchesNG(firstValue, secondValue);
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
    if (first.isUnnamedVar()) {
        return;
    }

    if (second.isUnnamedVar()) {
        return;
    }

    VarTerm firstClone = (VarTerm) first.clone();
    VarTerm secondClone = (VarTerm) second.clone();
    updateWithVarsCluster(new VarsCluster(firstClone, secondClone, this));
}

private boolean matchFirstVariable(VarTerm variable, Term term) {
    Term value = getConcreteValue(variable);
    return value != null && value.equals(term);
}

private boolean matchSecondVariable(Term term, VarTerm variable) {
    Term value = getConcreteValue(variable);

    if (value != null) {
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

    if (!haveCompatibleSignature(firstPredicate, secondPredicate)) {
        return false;
    }

    return matchPredicateTerms(firstPredicate, secondPredicate);
}

private boolean haveCompatibleNegation(Term first, Term second) {
    return isNegated(first) == isNegated(second);
}

private boolean isNegated(Term term) {
    return term.isLiteral() && ((Literal) term).negated();
}

private boolean haveCompatibleAnnotations(Term first, Term second) {
    if (!first.hasAnnotation()) {
        return true;
    }

    PredicatewAnnotation firstAnnotated = (PredicatewAnnotation) first;
    if (!firstAnnotated.hasAnnot()) {
        return true;
    }

    if (!second.hasAnnotation()) {
        return false;
    }

    PredicatewAnnotation secondAnnotated = (PredicatewAnnotation) second;
    if (!secondAnnotated.hasAnnot()) {
        return true;
    }

    return firstAnnotated.getAnnot()
            .compatibleAnnotations(secondAnnotated.getAnnot(), this);
}

private boolean haveCompatibleSignature(Predicate first, Predicate second) {
    if ((first.getTerms() == null) != (second.getTerms() == null)) {
        return false;
    }

    if (first.getTermsSize() != second.getTermsSize()) {
        return false;
    }

    if (first.getFunctor() == null) {
        return true;
    }

    return first.getFunctor().equals(second.getFunctor());
}

private boolean matchPredicateTerms(Predicate first, Predicate second) {
    int termCount = first.getTermsSize();

    for (int index = 0; index < termCount; index++) {
        if (!matchesNG(first.getTerm(index), second.getTerm(index))) {
            return false;
        }
    }

    return true;
}