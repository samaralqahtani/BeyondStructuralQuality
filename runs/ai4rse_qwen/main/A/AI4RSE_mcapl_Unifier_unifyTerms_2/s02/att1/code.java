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

    // Both are unnamed variables with no value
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
    // Handle non-structure terms
    if (!t1.isPredicate() || !t2.isPredicate()) {
        return handleNonStructureTerms(t1, t2);
    }

    // Both are structures
    return unifyStructures(t1, t2);
}

private boolean handleNonStructureTerms(Term t1, Term t2) {
    if (t1 instanceof VarTerm && ((VarTerm) t1).getValue() instanceof VarsCluster) {
        VarsCluster cluster = (VarsCluster) ((VarTerm) t1).getValue();
        if (t2 instanceof VarsCluster) {
            AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        } else {
            if (cluster.hasValue()) {
                return cluster.equals(t2);
            } else {
                cluster.setValue(t2);
                compose(cluster.getVarUnifier());
                return true;
            }
        }
    }
    return t1.equals(t2);
}

private boolean unifyStructures(Term t1, Term t2) {
    Predicate p1 = (Predicate) t1;
    Predicate p2 = (Predicate) t2;

    // Check literals negation
    if (!checkLiteralsNegation(p1, p2)) {
        return false;
    }

    // Check annotations compatibility
    if (!checkAnnotationsCompatibility(p1, p2)) {
        return false;
    }

    // Check functors and arity
    if (!p1.getFunctor().equals(p2.getFunctor()) || p1.getTermsSize() != p2.getTermsSize()) {
        return false;
    }

    // Unify inner terms
    return unifyInnerTerms(p1, p2);
}

private boolean checkLiteralsNegation(Predicate p1, Predicate p2) {
    if (p1.isLiteral() && p2.isLiteral() && ((Literal)p1).negated() != ((Literal)p2).negated()) {
        return false;
    }
    
    if (p1.isLiteral() && !p2.isLiteral() && ((Literal)p1).negated()) {
        return false;
    }
    
    if (p2.isLiteral() && !p1.isLiteral() && ((Literal)p2).negated()) {
        return false;
    }
    
    return true;
}

private boolean checkAnnotationsCompatibility(Predicate p1, Predicate p2) {
    if (p1.hasAnnotation() && !p2.hasAnnotation() && ((PredicatewAnnotation)p1).hasAnnot()) {
        return false;
    }
    
    if (p1.hasAnnotation() && p2.hasAnnotation()) {
        PredicatewAnnotation pa1 = (PredicatewAnnotation) p1;
        PredicatewAnnotation pa2 = (PredicatewAnnotation) p2;
        if (pa1.hasAnnot() && pa2.hasAnnot()) {
            if (!pa1.getAnnot().compatibleAnnotations(pa2.getAnnot(), this)) {
                return false;
            }
        }
    }
    
    return true;
}

private boolean unifyInnerTerms(Predicate p1, Predicate p2) {
    final int termsSize = p1.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!unifies(p1.getTerm(i), p2.getTerm(i))) {
            return false;
        }
    }
    return true;
}