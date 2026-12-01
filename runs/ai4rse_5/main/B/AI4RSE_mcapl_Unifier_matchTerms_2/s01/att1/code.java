public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }

    Term candidate = evaluateArithmeticExpression(t2g);

    if (candidate.isVar()) {
        return matchVariable(t1g, (VarTerm) candidate);
    }

    if (!t1g.isPredicate() || !candidate.isPredicate()) {
        return t1g.equals(candidate);
    }

    if (!haveCompatibleNegation(t1g, candidate)
            || !haveCompatibleAnnotations(t1g, candidate)) {
        return false;
    }

    return matchPredicates((Predicate) t1g, (Predicate) candidate);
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
            || first.getTermsSize() != second.getTermsSize()
            || !haveCompatibleFunctors(first, second)) {
        return false;
    }

    return matchPredicateTerms(first, second);
}

private boolean haveCompatibleTermLists(Predicate first, Predicate second) {
    return (first.getTerms() == null) == (second.getTerms() == null);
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