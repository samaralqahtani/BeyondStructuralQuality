public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }

    Term resolvedT2 = evaluateArithmeticExpression(t2g);

    if (resolvedT2.isVar()) {
        return matchVariable(t1g, (VarTerm) resolvedT2);
    }

    if (!t1g.isPredicate() || !resolvedT2.isPredicate()) {
        return t1g.equals(resolvedT2);
    }

    if (!hasCompatibleNegation(t1g, resolvedT2)
            || !hasCompatibleAnnotations(t1g, resolvedT2)) {
        return false;
    }

    return matchPredicates((Predicate) t1g, (Predicate) resolvedT2);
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
    Term value = function.get(variable);

    if (value != null && !(value instanceof VarsCluster)) {
        return matches(term, value);
    }

    return setVarValue(variable, term);
}

private boolean hasCompatibleNegation(Term first, Term second) {
    boolean firstIsLiteral = first.isLiteral();
    boolean secondIsLiteral = second.isLiteral();

    if (firstIsLiteral && secondIsLiteral) {
        return ((Literal) first).negated() == ((Literal) second).negated();
    }

    if (firstIsLiteral) {
        return !((Literal) first).negated();
    }

    return !secondIsLiteral || !((Literal) second).negated();
}

private boolean hasCompatibleAnnotations(Term first, Term second) {
    if (!first.hasAnnotation()) {
        return true;
    }

    PredicatewAnnotation firstPredicate = (PredicatewAnnotation) first;
    if (!firstPredicate.hasAnnot()) {
        return true;
    }

    if (!second.hasAnnotation()) {
        return false;
    }

    PredicatewAnnotation secondPredicate = (PredicatewAnnotation) second;
    return !secondPredicate.hasAnnot()
            || firstPredicate.getAnnot()
                    .compatibleAnnotations(secondPredicate.getAnnot(), this);
}

private boolean matchPredicates(Predicate first, Predicate second) {
    if (!haveCompatibleTerms(first, second)
            || !haveCompatibleFunctors(first, second)) {
        return false;
    }

    return matchPredicateTerms(first, second);
}

private boolean haveCompatibleTerms(Predicate first, Predicate second) {
    boolean firstHasTerms = first.getTerms() != null;
    boolean secondHasTerms = second.getTerms() != null;

    return firstHasTerms == secondHasTerms
            && first.getTermsSize() == second.getTermsSize();
}

private boolean haveCompatibleFunctors(Predicate first, Predicate second) {
    return first.getFunctor() == null
            || first.getFunctor().equals(second.getFunctor());
}

private boolean matchPredicateTerms(Predicate first, Predicate second) {
    int termCount = first.getTermsSize();

    // Do not use iterators; ListTermImpl requires indexed access here.
    for (int i = 0; i < termCount; i++) {
        if (!matches(first.getTerm(i), second.getTerm(i))) {
            return false;
        }
    }

    return true;
}