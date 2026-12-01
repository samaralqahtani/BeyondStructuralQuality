public boolean unifyTerms(Term t1g, Term t2g) {
    // Handle arithmetic expressions
    t1g = handleArithmeticExpression(t1g);
    t2g = handleArithmeticExpression(t2g);

    // Both are variables
    if (t1g.isVar() && t2g.isVar()) {
        return unifyVariables((VarTerm) t1g, (VarTerm) t2g);
    }

    // t1 is variable
    if (t1g.isVar()) {
        return unifyVariableWithTerm((VarTerm) t1g, t2g);
    }

    // t2 is variable
    if (t2g.isVar()) {
        return unifyVariableWithTerm((VarTerm) t2g, t1g);
    }

    // Both terms are not variables
    return unifyNonVariableTerms(t1g, t2g);
}

private Term handleArithmeticExpression(Term term) {
    if (term.isArithExpr()) {
        Term clonedTerm = (Term) term.clone();
        clonedTerm.apply(this);
        return clonedTerm;
    }
    return term;
}

private boolean unifyVariables(VarTerm t1gv, VarTerm t2gv) {
    Term t1vl = getValueIfNotCluster(function.get(t1gv));
    Term t2vl = getValueIfNotCluster(function.get(t2gv));

    if (bothHaveValues(t1vl, t2vl)) {
        return unifies(t1vl, t2vl);
    } else if (onlyFirstHasValue(t1vl, t2vl)) {
        return unifies(t2gv, t1vl);
    } else if (onlySecondHasValue(t1vl, t2vl)) {
        return unifies(t1gv, t2vl);
    } else {
        return handleUnvaluedVariables(t1gv, t2gv);
    }
}

private boolean bothHaveValues(Term t1vl, Term t2vl) {
    return t1vl != null && t2vl != null;
}

private boolean onlyFirstHasValue(Term t1vl, Term t2vl) {
    return t1vl != null && t2vl == null;
}

private boolean onlySecondHasValue(Term t1vl, Term t2vl) {
    return t1vl == null && t2vl != null;
}

private Term getValueIfNotCluster(Term term) {
    if (term instanceof VarsCluster) {
        return null;
    }
    return term;
}

private boolean handleUnvaluedVariables(VarTerm t1gv, VarTerm t2gv) {
    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        handleVariableClustering(t1gv, t2gv);
    }
    return true;
}

private void handleVariableClustering(VarTerm t1gv, VarTerm t2gv) {
    VarTerm t1c = (VarTerm) t1gv.clone();
    VarTerm t2c = (VarTerm) t2gv.clone();
    
    if (!vars_not_varclusters) {
        VarsCluster cluster = new VarsCluster(t1c, t2c, this);
        updateWithVarsCluster(cluster);
    } else {
        setVarValue(t1c, t2c);
    }
}

private boolean unifyVariableWithTerm(VarTerm varTerm, Term term) {
    Term varValue = function.get(varTerm);
    
    if (varHasConcreteValue(varValue)) {
        return unifies(varValue, term);
    } else if (!term.hasVar(varTerm)) {
        return setVarValue(varTerm, term);
    }
    
    return false;
}

private boolean varHasConcreteValue(Term varValue) {
    return varValue != null && !(varValue instanceof VarsCluster);
}

private boolean unifyNonVariableTerms(Term t1g, Term t2g) {
    if (isSimpleTerm(t1g) || isSimpleTerm(t2g)) {
        return handleSimpleOrSpecialCase(t1g, t2g);
    }

    if (!checkLiteralCompatibility(t1g, t2g)) {
        return false;
    }

    if (!checkAnnotationCompatibility(t1g, t2g)) {
        return false;
    }

    return unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private boolean isSimpleTerm(Term term) {
    return !term.isPredicate();
}

private boolean handleSimpleOrSpecialCase(Term t1g, Term t2g) {
    if (isSpecialVarTermCase(t1g)) {
        return handleSpecialVarTerm((VarTerm) t1g, t2g);
    }
    return t1g.equals(t2g);
}

private boolean isSpecialVarTermCase(Term term) {
    return term instanceof VarTerm && ((VarTerm) term).getValue() instanceof VarsCluster;
}

private boolean handleSpecialVarTerm(VarTerm varTerm, Term otherTerm) {
    VarsCluster cluster = (VarsCluster) varTerm.getValue();
    
    if (otherTerm instanceof VarsCluster) {
        AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        return false;
    } else {
        return handleClusterValue(cluster, otherTerm);
    }
}

private boolean handleClusterValue(VarsCluster cluster, Term otherTerm) {
    if (cluster.hasValue()) {
        return cluster.equals(otherTerm);
    } else {
        cluster.setValue(otherTerm);
        compose(cluster.getVarUnifier());
        return true;
    }
}

private boolean checkLiteralCompatibility(Term t1g, Term t2g) {
    if (bothAreNegatedLiteralsWithDifferentPolarity(t1g, t2g)) {
        return false;
    }
    
    if (firstIsNegatedLiteralAndSecondNot(t1g, t2g)) {
        return false;
    }
    
    if (secondIsNegatedLiteralAndFirstNot(t1g, t2g)) {
        return false;
    }
    
    return true;
}

private boolean bothAreNegatedLiteralsWithDifferentPolarity(Term t1g, Term t2g) {
    return t1g.isLiteral() && t2g.isLiteral() && 
           ((Literal)t1g).negated() != ((Literal)t2g).negated();
}

private boolean firstIsNegatedLiteralAndSecondNot(Term t1g, Term t2g) {
    return t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated();
}

private boolean secondIsNegatedLiteralAndFirstNot(Term t1g, Term t2g) {
    return t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated();
}

private boolean checkAnnotationCompatibility(Term t1g, Term t2g) {
    if (firstHasAnnotationsButSecondDoesNot(t1g, t2g)) {
        return false;
    }
    
    if (bothHaveAnnotations(t1g, t2g)) {
        return checkAnnotationCompatibilityBoth((PredicatewAnnotation) t1g, 
                                               (PredicatewAnnotation) t2g);
    }
    
    return true;
}

private boolean firstHasAnnotationsButSecondDoesNot(Term t1g, Term t2g) {
    return t1g.hasAnnotation() && !t2g.hasAnnotation() && 
           ((PredicatewAnnotation)t1g).hasAnnot();
}

private boolean bothHaveAnnotations(Term t1g, Term t2g) {
    return t1g.hasAnnotation() && t2g.hasAnnotation();
}

private boolean checkAnnotationCompatibilityBoth(PredicatewAnnotation pwa1, 
                                                PredicatewAnnotation pwa2) {
    if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
        return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
    }
    return true;
}

private boolean unifyPredicates(Predicate t1s, Predicate t2s) {
    if (!haveCompatibleStructure(t1s, t2s)) {
        return false;
    }
    
    if (!haveSameFunctor(t1s, t2s)) {
        return false;
    }
    
    return unifyPredicateTerms(t1s, t2s);
}

private boolean haveCompatibleStructure(Predicate t1s, Predicate t2s) {
    return (t1s.getTerms() == null && t2s.getTerms() == null) ||
           (t1s.getTerms() != null && t2s.getTerms() != null && 
            t1s.getTermsSize() == t2s.getTermsSize());
}

private boolean haveSameFunctor(Predicate t1s, Predicate t2s) {
    return t1s.getFunctor() == null || 
           t1s.getFunctor().equals(t2s.getFunctor());
}

private boolean unifyPredicateTerms(Predicate t1s, Predicate t2s) {
    final int termsSize = t1s.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!unifies(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}