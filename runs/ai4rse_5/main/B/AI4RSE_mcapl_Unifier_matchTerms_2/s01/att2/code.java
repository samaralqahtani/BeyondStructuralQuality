public boolean matchTerms(Term first, Term second) {
    if (second.isGround()) {
        return first.equals(second);
    }

    second = evaluateArithmeticExpression(second);

    if (second.isVar()) {
        return matchVariable(first, (VarTerm) second);
    }

    if (!first.isPredicate()) {
        return first.equals(second);
    }
    if (!second.isPredicate()) {
        return first.equals(second);
    }

    if (!hasCompatibleNegation(first, second)) {
        return false;
    }
    if (!hasCompatibleAnnotations(first, second)) {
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

private boolean matchVariable(Term term, VarTerm variable) {
    return java.util.Optional.ofNullable(function.get(variable))
            .filter(value -> !VarsCluster.class.isInstance(value))
            .map(value -> matches(term, value))
            .orElseGet(() -> setVarValue(variable, term));
}

private boolean hasCompatibleNegation(Term first, Term second) {
    return isNegatedLiteral(first) == isNegatedLiteral(second);
}

private boolean isNegatedLiteral(Term term) {
    return term.isLiteral() && ((Literal) term).negated();
}

private boolean hasCompatibleAnnotations(Term first, Term second) {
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

private boolean matchPredicates(Predicate first, Predicate second) {
    if (!haveCompatibleTermLists(first, second)) {
        return false;
    }
    if (first.getTermsSize() != second.getTermsSize()) {
        return false;
    }
    if (!haveCompatibleFunctors(first, second)) {
        return false;
    }

    return java.util.stream.IntStream.range(0, first.getTermsSize())
            .allMatch(index -> matches(
                    first.getTerm(index),
                    second.getTerm(index)));
}

private boolean haveCompatibleTermLists(Predicate first, Predicate second) {
    return (first.getTerms() == null) == (second.getTerms() == null);
}

private boolean haveCompatibleFunctors(Predicate first, Predicate second) {
    String firstFunctor = first.getFunctor();
    return firstFunctor == null || firstFunctor.equals(second.getFunctor());
}