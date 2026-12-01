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

private boolean unifyVariables(VarTerm t1, VarTerm t2) {
    Term t1Value = getVarValue(t1);
    Term t2Value = getVarValue(t2);

    if (t1Value != null && t2Value != null) {
        return unifies(t1Value, t2Value);
    }
    
    if (t1Value != null) {
        return unifies(t2, t1Value);
    }
    
    if (t2Value != null) {
        return unifies(t1, t2Value);
    }

    if (!t1.isUnnamedVar() && !t2.isUnnamedVar()) {
        handleVarClusterCreation(t1, t2);
    }
    
    return true;
}

private Term getVarValue(VarTerm var) {
    Term value = function.get(var);
    if (value instanceof VarsCluster) {
        return null;
    }
    return value;
}

private void handleVarClusterCreation(VarTerm t1, VarTerm t2) {
    VarTerm t1Clone = (VarTerm) t1.clone();
    VarTerm t2Clone = (VarTerm) t2.clone();
    
    if (!vars_not_varclusters) {
        VarsCluster cluster = new VarsCluster(t1Clone, t2Clone, this);
        updateWithVarsCluster(cluster);
    } else {
        setVarValue(t1Clone, t2Clone);
    }
}

private boolean unifyVariableWithTerm(VarTerm var, Term term) {
    Term varValue = getVarValue(var);
    
    if (varValue != null) {
        return unifies(varValue, term);
    } else if (!term.hasVar(var)) {
        return setVarValue(var, term);
    }
    
    return false;
}

private boolean unifyNonVariableTerms(Term t1, Term t2) {
    if (isSpecialVarClusterCase(t1)) {
        return handleVarClusterCase((VarTerm) t1, t2);
    }

    if (!t1.isPredicate() || !t2.isPredicate()) {
        return t1.equals(t2);
    }

    return unifyStructures(t1, t2);
}

private boolean isSpecialVarClusterCase(Term term) {
    return term instanceof VarTerm && 
           ((VarTerm) term).getValue() instanceof VarsCluster;
}

private boolean handleVarClusterCase(VarTerm varTerm, Term term) {
    VarsCluster cluster = (VarsCluster) varTerm.getValue();
    
    if (term instanceof VarsCluster) {
        AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        return true;
    } 
    
    if (cluster.hasValue()) {
        return cluster.equals(term);
    } else {
        cluster.setValue(term);
        compose(cluster.getVarUnifier());
        return true;
    }
}

private boolean unifyStructures(Term t1, Term t2) {
    if (!checkLiteralCompatibility(t1, t2)) {
        return false;
    }
    
    if (!checkAnnotationCompatibility(t1, t2)) {
        return false;
    }
    
    if (!checkBasicStructureCompatibility(t1, t2)) {
        return false;
    }
    
    return unifyStructureTerms((Predicate) t1, (Predicate) t2);
}

private boolean checkLiteralCompatibility(Term t1, Term t2) {
    boolean t1IsLiteral = t1.isLiteral();
    boolean t2IsLiteral = t2.isLiteral();
    
    if (t1IsLiteral && t2IsLiteral) {
        return ((Literal) t1).negated() == ((Literal) t2).negated();
    }
    
    if (t1IsLiteral && !t2IsLiteral) {
        return !((Literal) t1).negated();
    }
    
    if (t2IsLiteral && !t1IsLiteral) {
        return !((Literal) t2).negated();
    }
    
    return true;
}

private boolean checkAnnotationCompatibility(Term t1, Term t2) {
    boolean t1HasAnnot = t1.hasAnnotation() && ((PredicatewAnnotation) t1).hasAnnot();
    boolean t2HasAnnot = t2.hasAnnotation() && ((PredicatewAnnotation) t2).hasAnnot();
    
    if (t1HasAnnot && !t2.hasAnnotation()) {
        return false;
    }
    
    if (t1HasAnnot && t2HasAnnot) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2;
        return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
    }
    
    return true;
}

private boolean checkBasicStructureCompatibility(Term t1, Term t2) {
    Predicate p1 = (Predicate) t1;
    Predicate p2 = (Predicate) t2;
    
    // Check arity
    if ((p1.getTerms() == null) != (p2.getTerms() == null)) {
        return false;
    }
    
    if (p1.getTermsSize() != p2.getTermsSize()) {
        return false;
    }
    
    // Check functor
    if (p1.getFunctor() != null && 
        !p1.getFunctor().equals(p2.getFunctor())) {
        return false;
    }
    
    return true;
}

private boolean unifyStructureTerms(Predicate p1, Predicate p2) {
    final int termsSize = p1.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!unifies(p1.getTerm(i), p2.getTerm(i))) {
            return false;
        }
    }
    return true;
}