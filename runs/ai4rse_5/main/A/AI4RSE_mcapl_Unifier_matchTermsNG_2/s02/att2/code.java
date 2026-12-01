public boolean matchTermsNG(Term first, Term second) {
    Term evaluatedSecond = evaluateArithmeticExpression(second);

    if (first.isVar()) {
        return matchFromFirstVariable((VarTerm) first, evaluatedSecond);
    }
    if (evaluatedSecond.isVar()) {
        return matchSecondVariable(first, (VarTerm) evaluatedSecond);
    }
    if (!first.isPredicate() || !evaluatedSecond.isPredicate()) {
        return first.equals(evaluatedSecond);
    }

    return matchPredicates((Predicate) first, (Predicate) evaluatedSecond);
}

private Term evaluateArithmeticExpression(Term term) {
    if (!term.isArithExpr()) {
        return term;
    }

    Term evaluated = (Term) term.clone();
    evaluated.apply(this);
    return evaluated;
}

private boolean matchFromFirstVariable(VarTerm first, Term second) {
    if (second.isVar()) {
        return matchVariables(first, (VarTerm) second);
    }

    Term value = getConcreteValue(first);
    return value != null && value.equals(second);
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

    clusterNamedVariables(first, second);
    return true;
}

private boolean matchSecondVariable(Term first, VarTerm second) {
    Term value = getConcreteValue(second);

    if (value != null) {
        return matchesNG(first, value);
    }
    return setVarValue(second, first);
}

private Term getConcreteValue(VarTerm variable) {
    Term value = function.get(variable);
    return value instanceof VarsCluster ? null : value;
}

private void clusterNamedVariables(VarTerm first, VarTerm second) {
    if (first.isUnnamedVar() || second.isUnnamedVar()) {
        return;
    }

    VarTerm firstClone = (VarTerm) first.clone();
    VarTerm secondClone = (VarTerm) second.clone();
    updateWithVarsCluster(new VarsCluster(firstClone, secondClone, this));
}

private boolean matchPredicates(Predicate first, Predicate second) {
    return haveCompatibleNegation(first, second)
            && haveCompatibleAnnotations(first, second)
            && haveCompatibleSignature(first, second)
            && matchPredicateTerms(first, second);
}

private boolean haveCompatibleNegation(Predicate first, Predicate second) {
    return isNegated(first) == isNegated(second);
}

private boolean isNegated(Predicate predicate) {
    return predicate.isLiteral() && ((Literal) predicate).negated();
}

private boolean haveCompatibleAnnotations(Predicate first, Predicate second) {
    if (!first.hasAnnotation()) {
        return true;
    }

    PredicatewAnnotation annotatedFirst = (PredicatewAnnotation) first;
    if (!annotatedFirst.hasAnnot()) {
        return true;
    }
    if (!second.hasAnnotation()) {
        return false;
    }

    PredicatewAnnotation annotatedSecond = (PredicatewAnnotation) second;
    return !annotatedSecond.hasAnnot()
            || annotatedFirst.getAnnot()
                    .compatibleAnnotations(annotatedSecond.getAnnot(), this);
}

private boolean haveCompatibleSignature(Predicate first, Predicate second) {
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
    return java.util.stream.IntStream.range(0, first.getTermsSize())
            .allMatch(index ->
                    matchesNG(first.getTerm(index), second.getTerm(index)));
}