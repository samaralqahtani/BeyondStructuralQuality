public boolean matchTermsNG(Term t1g, Term t2g) {
    Term rightTerm = evaluateArithmeticExpression(t2g);

    if (t1g.isVar() && rightTerm.isVar()) {
        return matchVariablesNG((VarTerm) t1g, (VarTerm) rightTerm);
    }
    if (t1g.isVar()) {
        return matchLeftVariableNG((VarTerm) t1g, rightTerm);
    }
    if (rightTerm.isVar()) {
        return matchRightVariableNG(t1g, (VarTerm) rightTerm);
    }
    if (!t1g.isPredicate() || !rightTerm.isPredicate()) {
        return t1g.equals(rightTerm);
    }

    return matchPredicatesNG((Predicate) t1g, (Predicate) rightTerm);
}

private Term evaluateArithmeticExpression(Term term) {
    if (!term.isArithExpr()) {
        return term;
    }

    Term evaluatedTerm = (Term) term.clone();
    evaluatedTerm.apply(this);
    return evaluatedTerm;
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

    createVariableCluster(left, right);
    return true;
}

private Term getConcreteVariableValue(VarTerm variable) {
    Term value = function.get(variable);
    return value instanceof VarsCluster ? null : value;
}

private void createVariableCluster(VarTerm left, VarTerm right) {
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

    return matchPredicateArgumentsNG(left, right);
}

private boolean haveCompatibleNegation(Term left, Term right) {
    boolean leftIsLiteral = left.isLiteral();
    boolean rightIsLiteral = right.isLiteral();

    if (leftIsLiteral && rightIsLiteral) {
        return ((Literal) left).negated() == ((Literal) right).negated();
    }
    if (leftIsLiteral) {
        return !((Literal) left).negated();
    }
    if (rightIsLiteral) {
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

    PredicatewAnnotation leftPredicate = (PredicatewAnnotation) left;
    PredicatewAnnotation rightPredicate = (PredicatewAnnotation) right;

    if (!leftPredicate.hasAnnot() || !rightPredicate.hasAnnot()) {
        return true;
    }

    return leftPredicate.getAnnot()
            .compatibleAnnotations(rightPredicate.getAnnot(), this);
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

private boolean matchPredicateArgumentsNG(Predicate left, Predicate right) {
    int termCount = left.getTermsSize();
    for (int i = 0; i < termCount; i++) {
        if (!matchesNG(left.getTerm(i), right.getTerm(i))) {
            return false;
        }
    }
    return true;
}