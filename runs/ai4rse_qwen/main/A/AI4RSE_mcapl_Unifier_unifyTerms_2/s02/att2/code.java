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
        handleVarCluster(t1, t2);
    }

    return true;
}

private Term getVarValue(VarTerm var) {
    Term value = function.get(var);
    return (value instanceof VarsCluster) ? null : value;
}

private void handleVarCluster(VarTerm t1, VarTerm t2) {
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

private boolean unifyNonVariables(Term t1, Term t2) {
    if (!t1.isPredicate() || !t2.isPredicate()) {
        return handleNonStructureTerms(t1, t2);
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

private boolean unifyStructures(Predicate p1, Predicate p2) {
    if (!validateStructureCompatibility(p1, p2)) {
        return false;
    }

    return unifyInnerTerms(p1, p2);
}

private boolean validateStructureCompatibility(Predicate p1, Predicate p2) {
    if (!checkLiteralsCompatibility(p1, p2)) {
        return false;
    }

    if (!checkAnnotationsCompatibility(p1, p2)) {
        return false;
    }

    if (!p1.getFunctor().equals(p2.getFunctor())) {
        return false;
    }

    return p1.getTermsSize() == p2.getTermsSize();
}

private boolean checkLiteralsCompatibility(Predicate p1, Predicate p2) {
    if (p1.isLiteral() && p2.isLiteral()) {
        return ((Literal) p1).negated() == ((Literal) p2).negated();
    }
    
    if (p1.isLiteral() && !p2.isLiteral()) {
        return !((Literal) p1).negated();
    }
    
    if (p2.isLiteral() && !p1.isLiteral()) {
        return !((Literal) p2).negated();
    }
    
    return true;
}

private boolean checkAnnotationsCompatibility(Predicate p1, Predicate p2) {
    if (p1.hasAnnotation() && !p2.hasAnnotation()) {
        return !((PredicatewAnnotation) p1).hasAnnot();
    }
    
    if (p1.hasAnnotation() && p2.hasAnnotation()) {
        PredicatewAnnotation pa1 = (PredicatewAnnotation) p1;
        PredicatewAnnotation pa2 = (PredicatewAnnotation) p2;
        if (pa1.hasAnnot() && pa2.hasAnnot()) {
            return pa1.getAnnot().compatibleAnnotations(pa2.getAnnot(), this);
        }
    }
    
    return true;
}

private boolean unifyInnerTerms(Predicate p1, Predicate p2) {
    for (int i = 0; i < p1.getTermsSize(); i++) {
        if (!unifies(p1.getTerm(i), p2.getTerm(i))) {
            return false;
        }
    }
    return true;
}