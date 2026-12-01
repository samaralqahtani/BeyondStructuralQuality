public boolean unifyTerms(Term t1g, Term t2g) {
    // Handle arithmetic expressions
    t1g = handleArithmeticExpression(t1g);
    t2g = handleArithmeticExpression(t2g);

    // Both are variables
    if (t1g.isVar() && t2g.isVar()) {
        return unifyVariables((VarTerm) t1g, (VarTerm) t2g);
    }

    // Only t1 is variable
    if (t1g.isVar()) {
        return unifyVariableWithTerm((VarTerm) t1g, t2g);
    }

    // Only t2 is variable
    if (t2g.isVar()) {
        return unifyVariableWithTerm((VarTerm) t2g, t1g);
    }

    // Neither is a variable - handle non-variable terms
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

private boolean unifyVariables(VarTerm t1, VarTerm t2) {
    Term t1Value = getValueIfNotCluster(function.get(t1));
    Term t2Value = getValueIfNotCluster(function.get(t2));

    // Both have values
    if (t1Value != null && t2Value != null) {
        return unifies(t1Value, t2Value);
    }
    
    // Only t1 has value
    if (t1Value != null) {
        return unifies(t2, t1Value);
    }
    
    // Only t2 has value
    if (t2Value != null) {
        return unifies(t1, t2Value);
    }

    // Both are vars with no value
    if (!t1.isUnnamedVar() && !t2.isUnnamedVar()) {
        handleVariableBinding(t1, t2);
    }
    
    return true;
}

private Term getValueIfNotCluster(Term term) {
    if (term instanceof VarsCluster) {
        return null;
    }
    return term;
}

private void handleVariableBinding(VarTerm t1, VarTerm t2) {
    VarTerm t1Clone = (VarTerm) t1.clone();
    VarTerm t2Clone = (VarTerm) t2.clone();
    
    if (!vars_not_varclusters) {
        VarsCluster cluster = new VarsCluster(t1Clone, t2Clone, this);
        updateWithVarsCluster(cluster);
    } else {
        setVarValue(t1Clone, t2Clone);
    }
}

private boolean unifyVariableWithTerm(VarTerm varTerm, Term term) {
    Term varValue = function.get(varTerm);
    
    // If variable has a value, unify with that value
    if (varValue != null && !(varValue instanceof VarsCluster)) {
        return unifies(varValue, term);
    }
    
    // If variable doesn't occur in term, bind it
    if (!term.hasVar(varTerm)) {
        return setVarValue(varTerm, term);
    }
    
    return false;
}

private boolean unifyNonVariableTerms(Term t1, Term t2) {
    // Handle case where terms are not structures
    if (!t1.isPredicate() || !t2.isPredicate()) {
        return handleNonStructureTerms(t1, t2);
    }

    // Both terms are structures
    if (!checkCompatibility(t1, t2)) {
        return false;
    }

    return unifyStructures((Predicate) t1, (Predicate) t2);
}

private boolean handleNonStructureTerms(Term t1, Term t2) {
    if (t1 instanceof VarTerm && ((VarTerm) t1).getValue() instanceof VarsCluster) {
        return handleVarsClusterCase((VarTerm) t1, t2);
    }
    return t1.equals(t2);
}

private boolean handleVarsClusterCase(VarTerm varTerm, Term otherTerm) {
    VarsCluster cluster = (VarsCluster) varTerm.getValue();
    if (otherTerm instanceof VarsCluster) {
        AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        return true; // Default behavior for cluster-to-cluster
    } else {
        if (cluster.hasValue()) {
            return cluster.equals(otherTerm);
        } else {
            cluster.setValue(otherTerm);
            compose(cluster.getVarUnifier());
            return true;
        }
    }
}

private boolean checkCompatibility(Term t1, Term t2) {
    return checkLiteralCompatibility(t1, t2) && 
           checkAnnotationCompatibility(t1, t2);
}

private boolean checkLiteralCompatibility(Term t1, Term t2) {
    // Check literal negation compatibility
    if (t1.isLiteral() && t2.isLiteral() && 
        ((Literal)t1).negated() != ((Literal)t2).negated()) {
        return false;
    }

    // Check if non-literal with negated literal
    if (t1.isLiteral() && !t2.isLiteral() && ((Literal)t1).negated()) {
        return false;
    }
    if (t2.isLiteral() && !t1.isLiteral() && ((Literal)t2).negated()) {
        return false;
    }
    
    return true;
}

private boolean checkAnnotationCompatibility(Term t1, Term t2) {
    // Check annotation compatibility
    if (t1.hasAnnotation() && !t2.hasAnnotation() && 
        ((PredicatewAnnotation)t1).hasAnnot()) {
        return false;
    }

    // Check predicate annotation compatibility
    if (t1.hasAnnotation() && t2.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2;
        if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
            return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
        }
    }

    return true;
}

private boolean unifyStructures(Predicate p1, Predicate p2) {
    return checkArityCompatibility(p1, p2) && 
           checkFunctorCompatibility(p1, p2) && 
           unifyInnerTerms(p1, p2);
}

private boolean checkArityCompatibility(Predicate p1, Predicate p2) {
    // Check arity compatibility
    if ((p1.getTerms() == null && p2.getTerms() != null) || 
        (p1.getTerms() != null && p2.getTerms() == null)) {
        return false;
    }
    
    return p1.getTermsSize() == p2.getTermsSize();
}

private boolean checkFunctorCompatibility(Predicate p1, Predicate p2) {
    // Check functor compatibility
    if (p1.getFunctor() != null && 
        !p1.getFunctor().equals(p2.getFunctor())) {
        return false;
    }
    
    return true;
}

private boolean unifyInnerTerms(Predicate p1, Predicate p2) {
    // Unify inner terms
    final int termsSize = p1.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!unifies(p1.getTerm(i), p2.getTerm(i))) {
            return false;
        }
    }
    
    return true;
}