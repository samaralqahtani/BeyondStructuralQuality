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

private boolean matchPredicates(Predicate first, Predicate second) {
    if (!haveCompatibleNegation(first, second)
            || !haveCompatibleAnnotations(first, second)
            || !haveCompatibleSignatures(first, second)) {
        return false;
    }

    return matchPredicateArguments(first, second);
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

    PredicatewAnnotation firstAnnotated = (PredicatewAnnotation) first;
    if (!second.hasAnnotation()) {
        return !firstAnnotated.hasAnnot();
    }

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

private boolean matchPredicateArguments(Predicate first, Predicate second) {
    int termCount = first.getTermsSize();
    for (int i = 0; i < termCount; i++) {
        if (!matches(first.getTerm(i), second.getTerm(i))) {
            return false;
        }
    }
    return true;
}