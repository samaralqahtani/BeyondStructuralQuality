public boolean unifyTerms(Term t1g, Term t2g) {
    // Handle arithmetic expressions
    t1g = handleArithExpr(t1g);
    t2g = handleArithExpr(t2g);

    // Both are variables
    if (t1g.isVar() && t2g.isVar()) {
        return unifyVariables((VarTerm) t1g, (VarTerm) t2g);
    }

    // t1 is variable
    if (t1g.isVar()) {
        return unifyVarWithNonVar((VarTerm) t1g, t2g);
    }

    // t2 is variable
    if (t2g.isVar()) {
        return unifyVarWithNonVar((VarTerm) t2g, t1g);
    }

    // Both terms are not variables
    return unifyNonVariables(t1g, t2g);
}

private Term handleArithExpr(Term term) {
    if (term.isArithExpr()) {
        Term clonedTerm = (Term) term.clone();
        clonedTerm.apply(this);
        return clonedTerm;
    }
    return term;
}

private boolean unifyVariables(VarTerm t1gv, VarTerm t2gv) {
    Term t1vl = getValueIfNotCluster(t1gv);
    Term t2vl = getValueIfNotCluster(t2gv);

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
        handleVarToVarUnification(t1gv, t2gv);
    }
    
    return true;
}

private Term getValueIfNotCluster(VarTerm var) {
    Term value = function.get(var);
    if (value instanceof VarsCluster) {
        return null;
    }
    return value;
}

private void handleVarToVarUnification(VarTerm t1gv, VarTerm t2gv) {
    VarTerm t1c = (VarTerm) t1gv.clone();
    VarTerm t2c = (VarTerm) t2gv.clone();
    
    if (!vars_not_varclusters) {
        VarsCluster cluster = new VarsCluster(t1c, t2c, this);
        updateWithVarsCluster(cluster);
    } else {
        setVarValue(t1c, t2c);
    }
}

private boolean unifyVarWithNonVar(VarTerm varTerm, Term nonVarTerm) {
    Term varValue = function.get(varTerm);
    
    if (varValue != null && !(varValue instanceof VarsCluster)) {
        return unifies(varValue, nonVarTerm);
    } else if (!nonVarTerm.hasVar(varTerm)) {
        return setVarValue(varTerm, nonVarTerm);
    }
    
    return false;
}

private boolean unifyNonVariables(Term t1g, Term t2g) {
    // Handle special case with VarTerm containing VarsCluster
    if (t1g instanceof VarTerm && ((VarTerm) t1g).getValue() instanceof VarsCluster) {
        return handleVarsClusterCase((VarTerm) t1g, t2g);
    }

    // If any term is not a structure, they must be equal
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    // Both terms are structures - validate compatibility
    if (!areStructuresCompatible(t1g, t2g)) {
        return false;
    }

    // Unify inner terms
    return unifyStructureTerms((Predicate) t1g, (Predicate) t2g);
}

private boolean handleVarsClusterCase(VarTerm varTerm, Term otherTerm) {
    VarsCluster cl = (VarsCluster) varTerm.getValue();
    
    if (otherTerm instanceof VarsCluster) {
        AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        return true; // Assuming success as original had no handling
    } else {
        if (cl.hasValue()) {
            return cl.equals(otherTerm);
        } else {
            cl.setValue(otherTerm);
            compose(cl.getVarUnifier());
            return true;
        }
    }
}

private boolean areStructuresCompatible(Term t1g, Term t2g) {
    // Check literal negation compatibility
    if (!checkLiteralNegationCompatibility(t1g, t2g)) {
        return false;
    }
    
    // Check annotation compatibility
    if (!checkAnnotationCompatibility(t1g, t2g)) {
        return false;
    }
    
    // Check structure compatibility
    return checkStructureCompatibility(t1g, t2g);
}

private boolean checkLiteralNegationCompatibility(Term t1g, Term t2g) {
    if (t1g.isLiteral() && t2g.isLiteral() && 
        ((Literal)t1g).negated() != ((Literal)t2g).negated()) {
        return false;
    }
    
    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated()) {
        return false;
    }
    
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated()) {
        return false;
    }
    
    return true;
}

private boolean checkAnnotationCompatibility(Term t1g, Term t2g) {
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation)t1g).hasAnnot()) {
        return false;
    }
    
    if (t1g.hasAnnotation() && t2g.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1g;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2g;
        if (pwa1.hasAnnot() && pwa2.hasAnnot() && 
            !pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this)) {
            return false;
        }
    }
    
    return true;
}

private boolean checkStructureCompatibility(Term t1g, Term t2g) {
    Predicate t1s = (Predicate) t1g;
    Predicate t2s = (Predicate) t2g;
    
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || 
        (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }
    
    if (t1s.getTermsSize() != t2s.getTermsSize()) {
        return false;
    }
    
    if (t1s.getFunctor() != null && 
        !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }
    
    return true;
}

private boolean unifyStructureTerms(Predicate t1s, Predicate t2s) {
    final int ts = t1s.getTermsSize();
    for (int i = 0; i < ts; i++) {
        if (!unifies(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}