public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }

    Term matchTerm = evaluateArithmeticExpression(t2g);
    if (matchTerm.isVar()) {
        return matchVariable(t1g, (VarTerm) matchTerm);
    }

    if (!t1g.isPredicate() || !matchTerm.isPredicate()) {
        return t1g.equals(matchTerm);
    }

    if (!haveCompatibleLiteralNegation(t1g, matchTerm)
            || !haveCompatibleAnnotations(t1g, matchTerm)) {
        return false;
    }

    return matchPredicates((Predicate) t1g, (Predicate) matchTerm);
}

private Term evaluateArithmeticExpression(Term term) {
    if (!term.isArithExpr()) {
        return term;
    }

    Term evaluatedTerm = (Term) term.clone();
    evaluatedTerm.apply(this);
    return evaluatedTerm;
}

private boolean matchVariable(Term source, VarTerm variable) {
    Term value = function.get(variable);
    if (value != null && !(value instanceof VarsCluster)) {
        return matches(source, value);
    }
    return setVarValue(variable, source);
}

private boolean haveCompatibleLiteralNegation(Term first, Term second) {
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
    for (int i = 0; i < termCount; i++) {
        if (!matches(first.getTerm(i), second.getTerm(i))) {
            return false;
        }
    }
    return true;
}