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

    // Neither is variable
    return unifyNonVariables(t1g, t2g);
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
    Term t1vl = getVariableValue(t1gv);
    Term t2vl = getVariableValue(t2gv);

    // Both have values
    if (t1vl != null && t2vl != null) {
        return unifies(t1vl, t2vl);
    }
    
    // Only t1 has value
    if (t1vl != null) {
        return unifies(t2gv, t1vl);
    }
    
    // Only t2 has value
    if (t2vl != null) {
        return unifies(t1gv, t2vl);
    }

    // Both are vars with no value
    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        handleVariableCluster(t1gv, t2gv);
    }
    
    return true;
}

private Term getVariableValue(VarTerm var) {
    Term value = function.get(var);
    return (value instanceof VarsCluster) ? null : value;
}

private void handleVariableCluster(VarTerm t1, VarTerm t2) {
    VarTerm t1c = (VarTerm) t1.clone();
    VarTerm t2c = (VarTerm) t2.clone();
    
    if (!vars_not_varclusters) {
        VarsCluster cluster = new VarsCluster(t1c, t2c, this);
        updateWithVarsCluster(cluster);
    } else {
        setVarValue(t1c, t2c);
    }
}

private boolean unifyVariableWithTerm(VarTerm var, Term term) {
    Term varValue = getVariableValue(var);
    
    if (varValue != null) {
        return unifies(varValue, term);
    } else if (!term.hasVar(var)) {
        return setVarValue(var, term);
    }
    
    return false;
}

private boolean unifyNonVariables(Term t1, Term t2) {
    // Handle non-structure terms
    if (!t1.isPredicate() || !t2.isPredicate()) {
        return handleNonStructureTerms(t1, t2);
    }

    // Handle structure terms
    return unifyStructures(t1, t2);
}

private boolean handleNonStructureTerms(Term t1, Term t2) {
    if (t1 instanceof VarTerm && ((VarTerm) t1).getValue() instanceof VarsCluster) {
        return handleVarsClusterComparison((VarTerm) t1, t2);
    }
    return t1.equals(t2);
}

private boolean handleVarsClusterComparison(VarTerm varTerm, Term otherTerm) {
    VarsCluster cluster = (VarsCluster) varTerm.getValue();
    
    if (otherTerm instanceof VarsCluster) {
        AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        return true;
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

private boolean unifyStructures(Term t1g, Term t2g) {
    Predicate t1s = (Predicate) t1g;
    Predicate t2s = (Predicate) t2g;

    // Check literals compatibility
    if (!checkLiteralsCompatibility(t1g, t2g)) {
        return false;
    }

    // Check annotations compatibility
    if (!checkAnnotationsCompatibility(t1g, t2g)) {
        return false;
    }

    // Check arity and functor
    if (!checkArityAndFunctor(t1s, t2s)) {
        return false;
    }

    // Unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean checkLiteralsCompatibility(Term t1, Term t2) {
    if (t1.isLiteral() && t2.isLiteral()) {
        return ((Literal) t1).negated() == ((Literal) t2).negated();
    }
    
    if (t1.isLiteral() && !t2.isLiteral() && ((Literal) t1).negated()) {
        return false;
    }
    
    if (t2.isLiteral() && !t1.isLiteral() && ((Literal) t2).negated()) {
        return false;
    }
    
    return true;
}

private boolean checkAnnotationsCompatibility(Term t1, Term t2) {
    if (t1.hasAnnotation() && !t2.hasAnnotation() && ((PredicatewAnnotation) t1).hasAnnot()) {
        return false;
    }
    
    if (t1.hasAnnotation() && t2.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2;
        
        if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
            return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
        }
    }
    
    return true;
}

private boolean checkArityAndFunctor(Predicate t1s, Predicate t2s) {
    // Different arities
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || 
        (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }
    
    if (t1s.getTermsSize() != t2s.getTermsSize()) {
        return false;
    }

    // Different functor
    if (t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }
    
    return true;
}

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    final int termsSize = t1s.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!unifies(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}