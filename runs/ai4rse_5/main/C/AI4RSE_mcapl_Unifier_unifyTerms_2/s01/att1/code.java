public boolean unifyTerms(Term t1g, Term t2g) {
    Term t1 = evaluateArithmeticTerm(t1g);
    Term t2 = evaluateArithmeticTerm(t2g);

    if (t1.isVar() && t2.isVar()) {
        return unifyVariables((VarTerm) t1, (VarTerm) t2);
    }
    if (t1.isVar()) {
        return unifyVariableWithTerm((VarTerm) t1, t2);
    }
    if (t2.isVar()) {
        return unifyVariableWithTerm((VarTerm) t2, t1);
    }
    if (!t1.isPredicate() || !t2.isPredicate()) {
        return unifyNonPredicateTerms(t1, t2);
    }

    return unifyPredicates(t1, t2);
}

private Term evaluateArithmeticTerm(Term term) {
    if (!term.isArithExpr()) {
        return term;
    }

    Term evaluated = (Term) term.clone();
    evaluated.apply(this);
    return evaluated;
}

private boolean unifyVariables(VarTerm first, VarTerm second) {
    Term firstValue = getBoundValue(first);
    Term secondValue = getBoundValue(second);

    if (firstValue != null && secondValue != null) {
        return unifies(firstValue, secondValue);
    }
    if (firstValue != null) {
        return unifies(second, firstValue);
    }
    if (secondValue != null) {
        return unifies(first, secondValue);
    }

    linkUnboundVariables(first, second);
    return true;
}

private Term getBoundValue(VarTerm variable) {
    Term value = function.get(variable);
    return value instanceof VarsCluster ? null : value;
}

private void linkUnboundVariables(VarTerm first, VarTerm second) {
    if (first.isUnnamedVar() || second.isUnnamedVar()) {
        return;
    }

    VarTerm firstCopy = (VarTerm) first.clone();
    VarTerm secondCopy = (VarTerm) second.clone();

    if (vars_not_varclusters) {
        setVarValue(firstCopy, secondCopy);
    } else {
        updateWithVarsCluster(new VarsCluster(firstCopy, secondCopy, this));
    }
}

private boolean unifyVariableWithTerm(VarTerm variable, Term term) {
    Term value = function.get(variable);

    if (value != null && !(value instanceof VarsCluster)) {
        return unifies(value, term);
    }
    if (term.hasVar(variable)) {
        return false;
    }

    return setVarValue(variable, term);
}

private boolean unifyNonPredicateTerms(Term first, Term second) {
    VarsCluster cluster = getVariableCluster(first);
    if (cluster == null) {
        return first.equals(second);
    }

    if (second instanceof VarsCluster) {
        AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        return first.equals(second);
    }
    if (cluster.hasValue()) {
        return cluster.equals(second);
    }

    cluster.setValue(second);
    compose(cluster.getVarUnifier());
    return true;
}

private VarsCluster getVariableCluster(Term term) {
    if (!(term instanceof VarTerm)) {
        return null;
    }

    Term value = ((VarTerm) term).getValue();
    return value instanceof VarsCluster ? (VarsCluster) value : null;
}

private boolean unifyPredicates(Term first, Term second) {
    if (!haveCompatibleNegation(first, second)) {
        return false;
    }
    if (!haveCompatibleAnnotations(first, second)) {
        return false;
    }

    Predicate firstPredicate = (Predicate) first;
    Predicate secondPredicate = (Predicate) second;

    if (!haveCompatibleSignatures(firstPredicate, secondPredicate)) {
        return false;
    }

    return unifyPredicateTerms(firstPredicate, secondPredicate);
}

private boolean haveCompatibleNegation(Term first, Term second) {
    boolean firstLiteral = first.isLiteral();
    boolean secondLiteral = second.isLiteral();

    if (firstLiteral && secondLiteral) {
        return ((Literal) first).negated() == ((Literal) second).negated();
    }
    if (firstLiteral) {
        return !((Literal) first).negated();
    }
    if (secondLiteral) {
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

    PredicatewAnnotation firstAnnotated = (PredicatewAnnotation) first;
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

private boolean unifyPredicateTerms(Predicate first, Predicate second) {
    int termCount = first.getTermsSize();

    // Do not use iterators; ListTermImpl requires indexed access.
    for (int i = 0; i < termCount; i++) {
        if (!unifies(first.getTerm(i), second.getTerm(i))) {
            return false;
        }
    }

    return true;
}