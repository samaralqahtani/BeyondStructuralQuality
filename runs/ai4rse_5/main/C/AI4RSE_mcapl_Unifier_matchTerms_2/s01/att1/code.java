public boolean matchTerms(Term t1, Term t2) {
    if (t2.isGround()) {
        return t1.equals(t2);
    }

    t2 = evaluateArithmeticExpression(t2);

    if (t2.isVar()) {
        return matchVariable(t1, (VarTerm) t2);
    }

    if (!t1.isPredicate() || !t2.isPredicate()) {
        return t1.equals(t2);
    }

    if (!haveCompatibleNegation(t1, t2)
            || !haveCompatibleAnnotations(t1, t2)) {
        return false;
    }

    return matchPredicates((Predicate) t1, (Predicate) t2);
}

private Term evaluateArithmeticExpression(Term term) {
    if (!term.isArithExpr()) {
        return term;
    }

    Term evaluated = (Term) term.clone();
    evaluated.apply(this);
    return evaluated;
}

private boolean matchVariable(Term value, VarTerm variable) {
    Term existingValue = function.get(variable);

    if (existingValue != null && !(existingValue instanceof VarsCluster)) {
        return matches(value, existingValue);
    }

    return setVarValue(variable, value);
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

    return !secondIsLiteral || !((Literal) second).negated();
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
    return !firstPredicate.hasAnnot()
            || !secondPredicate.hasAnnot()
            || firstPredicate.getAnnot()
                    .compatibleAnnotations(secondPredicate.getAnnot(), this);
}

private boolean matchPredicates(Predicate first, Predicate second) {
    if (!haveCompatibleTerms(first, second)
            || !haveCompatibleFunctors(first, second)) {
        return false;
    }

    for (int i = 0; i < first.getTermsSize(); i++) {
        if (!matches(first.getTerm(i), second.getTerm(i))) {
            return false;
        }
    }

    return true;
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