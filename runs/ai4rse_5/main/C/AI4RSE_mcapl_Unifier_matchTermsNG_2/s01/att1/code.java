public boolean matchTermsNG(Term t1g, Term t2g) {
    Term right = evaluateArithmeticExpression(t2g);

    if (t1g.isVar() && right.isVar()) {
        return matchVariablesNG((VarTerm) t1g, (VarTerm) right);
    }
    if (t1g.isVar()) {
        return matchLeftVariableNG((VarTerm) t1g, right);
    }
    if (right.isVar()) {
        return matchRightVariableNG(t1g, (VarTerm) right);
    }
    if (!t1g.isPredicate() || !right.isPredicate()) {
        return t1g.equals(right);
    }

    return matchPredicatesNG((Predicate) t1g, (Predicate) right);
}

private Term evaluateArithmeticExpression(Term term) {
    if (!term.isArithExpr()) {
        return term;
    }

    Term evaluated = (Term) term.clone();
    evaluated.apply(this);
    return evaluated;
}

private boolean matchVariablesNG(VarTerm left, VarTerm right) {
    Term leftValue = getNonClusterValue(left);
    Term rightValue = getNonClusterValue(right);

    if (leftValue != null && rightValue != null) {
        return matchesNG(leftValue, rightValue);
    }
    if (leftValue != null) {
        return false;
    }
    if (rightValue != null) {
        return matchesNG(left, rightValue);
    }

    clusterVariables(left, right);
    return true;
}

private Term getNonClusterValue(VarTerm variable) {
    Term value = function.get(variable);
    return value instanceof VarsCluster ? null : value;
}

private void clusterVariables(VarTerm left, VarTerm right) {
    if (left.isUnnamedVar() || right.isUnnamedVar()) {
        return;
    }

    VarTerm leftClone = (VarTerm) left.clone();
    VarTerm rightClone = (VarTerm) right.clone();
    updateWithVarsCluster(new VarsCluster(leftClone, rightClone, this));
}

private boolean matchLeftVariableNG(VarTerm variable, Term term) {
    Term value = getNonClusterValue(variable);
    if (value != null) {
        return value.equals(term);
    }

    return false;
}

private boolean matchRightVariableNG(Term term, VarTerm variable) {
    Term value = getNonClusterValue(variable);
    return value != null
            ? matchesNG(term, value)
            : setVarValue(variable, term);
}

private boolean matchPredicatesNG(Predicate left, Predicate right) {
    if (!haveCompatibleNegation(left, right)) {
        return false;
    }
    if (!haveCompatibleAnnotations(left, right)) {
        return false;
    }
    if (!haveCompatibleSignatures(left, right)) {
        return false;
    }

    return matchPredicateTermsNG(left, right);
}

private boolean haveCompatibleNegation(Term left, Term right) {
    boolean leftLiteral = left.isLiteral();
    boolean rightLiteral = right.isLiteral();

    if (leftLiteral && rightLiteral) {
        return ((Literal) left).negated() == ((Literal) right).negated();
    }
    if (leftLiteral) {
        return !((Literal) left).negated();
    }
    if (rightLiteral) {
        return !((Literal) right).negated();
    }

    return true;
}

private boolean haveCompatibleAnnotations(Term left, Term right) {
    if (left.hasAnnotation() && !right.hasAnnotation()) {
        return !((PredicatewAnnotation) left).hasAnnot();
    }
    if (!left.hasAnnotation() || !right.hasAnnotation()) {
        return true;
    }

    PredicatewAnnotation leftAnnotated = (PredicatewAnnotation) left;
    PredicatewAnnotation rightAnnotated = (PredicatewAnnotation) right;

    if (!leftAnnotated.hasAnnot() || !rightAnnotated.hasAnnot()) {
        return true;
    }

    return leftAnnotated.getAnnot()
            .compatibleAnnotations(rightAnnotated.getAnnot(), this);
}

private boolean haveCompatibleSignatures(Predicate left, Predicate right) {
    if ((left.getTerms() == null) != (right.getTerms() == null)) {
        return false;
    }
    if (left.getTermsSize() != right.getTermsSize()) {
        return false;
    }

    return left.getFunctor() == null
            || left.getFunctor().equals(right.getFunctor());
}

private boolean matchPredicateTermsNG(Predicate left, Predicate right) {
    int termCount = left.getTermsSize();
    for (int i = 0; i < termCount; i++) {
        if (!matchesNG(left.getTerm(i), right.getTerm(i))) {
            return false;
        }
    }
    return true;
}