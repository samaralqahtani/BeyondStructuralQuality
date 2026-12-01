public boolean matchTerms(Term source, Term pattern) {
    if (pattern.isGround()) {
        return source.equals(pattern);
    }

    Term resolvedPattern = evaluateArithmetic(pattern);

    if (resolvedPattern.isVar()) {
        return matchVariable(source, (VarTerm) resolvedPattern);
    }

    if (!source.isPredicate() || !resolvedPattern.isPredicate()) {
        return source.equals(resolvedPattern);
    }

    if (!hasCompatibleNegation(source, resolvedPattern)) {
        return false;
    }

    if (!hasCompatibleAnnotations(source, resolvedPattern)) {
        return false;
    }

    return matchPredicates((Predicate) source, (Predicate) resolvedPattern);
}

private Term evaluateArithmetic(Term term) {
    if (!term.isArithExpr()) {
        return term;
    }

    Term evaluated = (Term) term.clone();
    evaluated.apply(this);
    return evaluated;
}

private boolean matchVariable(Term source, VarTerm variable) {
    Term value = function.get(variable);

    if (value == null || value instanceof VarsCluster) {
        return setVarValue(variable, source);
    }

    return matches(source, value);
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

    PredicatewAnnotation firstPredicate = (PredicatewAnnotation) first;
    if (!firstPredicate.hasAnnot()) {
        return true;
    }

    if (!second.hasAnnotation()) {
        return false;
    }

    PredicatewAnnotation secondPredicate = (PredicatewAnnotation) second;
    if (!secondPredicate.hasAnnot()) {
        return true;
    }

    return firstPredicate.getAnnot()
            .compatibleAnnotations(secondPredicate.getAnnot(), this);
}

private boolean matchPredicates(Predicate first, Predicate second) {
    if (!haveCompatibleArity(first, second)) {
        return false;
    }

    if (!haveCompatibleFunctors(first, second)) {
        return false;
    }

    return matchPredicateArguments(first, second);
}

private boolean haveCompatibleArity(Predicate first, Predicate second) {
    boolean firstHasTerms = first.getTerms() != null;
    boolean secondHasTerms = second.getTerms() != null;

    if (firstHasTerms != secondHasTerms) {
        return false;
    }

    return first.getTermsSize() == second.getTermsSize();
}

private boolean haveCompatibleFunctors(Predicate first, Predicate second) {
    String firstFunctor = first.getFunctor();
    return firstFunctor == null || firstFunctor.equals(second.getFunctor());
}

private boolean matchPredicateArguments(Predicate first, Predicate second) {
    int argumentCount = first.getTermsSize();

    for (int index = 0; index < argumentCount; index++) {
        if (!matches(first.getTerm(index), second.getTerm(index))) {
            return false;
        }
    }

    return true;
}