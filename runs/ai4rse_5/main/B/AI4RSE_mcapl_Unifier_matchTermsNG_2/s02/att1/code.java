public boolean matchTermsNG(Term t1, Term t2) {
    t2 = evaluateArithmeticExpression(t2);

    if (t1.isVar() && t2.isVar()) {
        return matchVariablesNG((VarTerm) t1, (VarTerm) t2);
    }
    if (t1.isVar()) {
        return matchLeftVariableNG((VarTerm) t1, t2);
    }
    if (t2.isVar()) {
        return matchRightVariableNG(t1, (VarTerm) t2);
    }
    if (!t1.isPredicate() || !t2.isPredicate()) {
        return t1.equals(t2);
    }

    return matchPredicatesNG((Predicate) t1, (Predicate) t2);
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
    Term leftValue = getConcreteVariableValue(left);
    Term rightValue = getConcreteVariableValue(right);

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

private Term getConcreteVariableValue(VarTerm variable) {
    Term value = function.get(variable);
    return value instanceof VarsCluster ? null : value;
}

private void clusterVariables(VarTerm left, VarTerm right) {
    if (left.isUnnamedVar() || right.isUnnamedVar()) {
        return;
    }

    VarTerm leftCopy = (VarTerm) left.clone();
    VarTerm rightCopy = (VarTerm) right.clone();
    updateWithVarsCluster(new VarsCluster(leftCopy, rightCopy, this));
}

private boolean matchLeftVariableNG(VarTerm variable, Term term) {
    Term value = getConcreteVariableValue(variable);
    return value != null && value.equals(term);
}

private boolean matchRightVariableNG(Term term, VarTerm variable) {
    Term value = getConcreteVariableValue(variable);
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

private boolean haveCompatibleNegation(Predicate left, Predicate right) {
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

private boolean haveCompatibleAnnotations(Predicate left, Predicate right) {
    boolean leftSupportsAnnotations = left.hasAnnotation();
    boolean rightSupportsAnnotations = right.hasAnnotation();

    if (leftSupportsAnnotations && !rightSupportsAnnotations) {
        return !((PredicatewAnnotation) left).hasAnnot();
    }
    if (!leftSupportsAnnotations || !rightSupportsAnnotations) {
        return true;
    }

    PredicatewAnnotation annotatedLeft = (PredicatewAnnotation) left;
    PredicatewAnnotation annotatedRight = (PredicatewAnnotation) right;

    if (!annotatedLeft.hasAnnot() || !annotatedRight.hasAnnot()) {
        return true;
    }

    return annotatedLeft.getAnnot()
            .compatibleAnnotations(annotatedRight.getAnnot(), this);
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
    for (int i = 0; i < left.getTermsSize(); i++) {
        if (!matchesNG(left.getTerm(i), right.getTerm(i))) {
            return false;
        }
    }
    return true;
}