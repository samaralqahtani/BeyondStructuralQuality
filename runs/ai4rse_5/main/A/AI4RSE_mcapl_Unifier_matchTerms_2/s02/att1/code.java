public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }

    Term resolvedTerm = evaluateArithmeticExpression(t2g);

    if (resolvedTerm.isVar()) {
        return matchVariable(t1g, (VarTerm) resolvedTerm);
    }

    if (!t1g.isPredicate() || !resolvedTerm.isPredicate()) {
        return t1g.equals(resolvedTerm);
    }

    if (!haveCompatibleNegation(t1g, resolvedTerm)
            || !haveCompatibleAnnotations(t1g, resolvedTerm)) {
        return false;
    }

    return matchPredicates((Predicate) t1g, (Predicate) resolvedTerm);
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

private boolean haveCompatibleNegation(Term first, Term second) {
    return isNegatedLiteral(first) == isNegatedLiteral(second);
}

private boolean isNegatedLiteral(Term term) {
    return term.isLiteral() && ((Literal) term).negated();
}

private boolean haveCompatibleAnnotations(Term first, Term second) {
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
    if ((first.getTerms() == null) != (second.getTerms() == null)) {
        return false;
    }

    return first.getTermsSize() == second.getTermsSize();
}

private boolean haveCompatibleFunctors(Predicate first, Predicate second) {
    return first.getFunctor() == null
            || first.getFunctor().equals(second.getFunctor());
}

private boolean matchPredicateTerms(Predicate first, Predicate second) {
    int termCount = first.getTermsSize();

    for (int i = 0; i < termCount; i++) {
        if (!matches(first.getTerm(i), second.getTerm(i))) {
            return false;
        }
    }

    return true;
}