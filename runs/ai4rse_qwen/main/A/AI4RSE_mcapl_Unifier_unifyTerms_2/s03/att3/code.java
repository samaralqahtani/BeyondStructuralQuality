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

    if (t1vl != null && t2vl != null) {
        return unifies(t1vl, t2vl);
    }
    
    if (t1vl != null) {
        return unifies(t2gv, t1vl);
    }
    
    if (t2vl != null) {
        return unifies(t1gv, t2vl);
    }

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
    if (!t1.isPredicate() || !t2.isPredicate()) {
        return handleNonStructureTerms(t1, t2);
    }
    return unifyStructures((Predicate) t1, (Predicate) t2);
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
    }
    
    if (cluster.hasValue()) {
        return cluster.equals(otherTerm);
    }
    
    cluster.setValue(otherTerm);
    compose(cluster.getVarUnifier());
    return true;
}

private boolean unifyStructures(Predicate t1s, Predicate t2s) {
    return checkLiteralsCompatibility(t1s, t2s) &&
           checkAnnotationsCompatibility(t1s, t2s) &&
           checkArityAndFunctor(t1s, t2s) &&
           unifyInnerTerms(t1s, t2s);
}

private boolean checkLiteralsCompatibility(Predicate t1s, Predicate t2s) {
    boolean t1IsLiteral = t1s instanceof Literal;
    boolean t2IsLiteral = t2s instanceof Literal;
    
    if (t1IsLiteral && t2IsLiteral) {
        return ((Literal) t1s).negated() == ((Literal) t2s).negated();
    }
    
    if (t1IsLiteral && !t2IsLiteral) {
        return !((Literal) t1s).negated();
    }
    
    if (t2IsLiteral && !t1IsLiteral) {
        return !((Literal) t2s).negated();
    }
    
    return true;
}

private boolean checkAnnotationsCompatibility(Predicate t1s, Predicate t2s) {
    boolean t1HasAnnotation = t1s instanceof PredicatewAnnotation;
    boolean t2HasAnnotation = t2s instanceof PredicatewAnnotation;
    
    if (!t1HasAnnotation && !t2HasAnnotation) {
        return true;
    }
    
    if (t1HasAnnotation && !t2HasAnnotation) {
        return !((PredicatewAnnotation) t1s).hasAnnot();
    }
    
    if (!t1HasAnnotation && t2HasAnnotation) {
        return !((PredicatewAnnotation) t2s).hasAnnot();
    }
    
    // Both have annotations
    PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1s;
    PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2s;
    
    if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
        return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
    }
    
    return true;
}

private boolean checkArityAndFunctor(Predicate t1s, Predicate t2s) {
    boolean t1HasTerms = t1s.getTerms() != null;
    boolean t2HasTerms = t2s.getTerms() != null;
    
    if (t1HasTerms != t2HasTerms) {
        return false;
    }
    
    if (t1HasTerms && t1s.getTermsSize() != t2s.getTermsSize()) {
        return false;
    }

    if (t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }
    
    return true;
}

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    int termsSize = t1s.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!unifies(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}