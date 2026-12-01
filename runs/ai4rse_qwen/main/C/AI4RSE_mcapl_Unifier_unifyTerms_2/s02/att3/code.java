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
    return unifyNonVarTerms(t1g, t2g);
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

    if (t1vl != null && t2vl != null) {
        return unifies(t1vl, t2vl);
    }
    
    if (t1vl != null) {
        return unifies(t2gv, t1vl);
    }
    
    if (t2vl != null) {
        return unifies(t1gv, t2vl);
    }

    // Both are var (not unnamedvar) with no value, like X=Y
    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        handleVarToVarUnification(t1gv, t2gv);
    }
    
    return true;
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

private Term getValueIfNotCluster(VarTerm varTerm) {
    Term value = function.get(varTerm);
    if (value instanceof VarsCluster) {
        return null;
    }
    return value;
}

private boolean unifyVarWithNonVar(VarTerm varTerm, Term nonVarTerm) {
    Term varValue = getValueIfNotCluster(varTerm);
    
    if (varValue != null) {
        return unifies(varValue, nonVarTerm);
    } else if (!nonVarTerm.hasVar(varTerm)) {
        return setVarValue(varTerm, nonVarTerm);
    }
    
    return false;
}

private boolean unifyNonVarTerms(Term t1g, Term t2g) {
    // If any term is not a structure (number/string), they must be equal
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return handleNonStructureTerms(t1g, t2g);
    }

    // Both terms are structures
    return unifyStructures(t1g, t2g);
}

private boolean handleNonStructureTerms(Term t1g, Term t2g) {
    if (t1g instanceof VarTerm && ((VarTerm) t1g).getValue() instanceof VarsCluster) {
        return handleVarsClusterCase((VarTerm) t1g, t2g);
    }
    return t1g.equals(t2g);
}

private boolean handleVarsClusterCase(VarTerm varTerm, Term otherTerm) {
    VarsCluster cl = (VarsCluster) varTerm.getValue();
    if (otherTerm instanceof VarsCluster) {
        AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        return true; // Assuming we continue after warning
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

private boolean unifyStructures(Term t1g, Term t2g) {
    // Check negation compatibility
    if (!checkNegationCompatibility(t1g, t2g)) {
        return false;
    }

    // Check annotation compatibility
    if (!checkAnnotationCompatibility(t1g, t2g)) {
        return false;
    }

    // Cast to predicates for structure unification
    Predicate t1s = (Predicate) t1g;
    Predicate t2s = (Predicate) t2g;

    // Different arities
    if (hasDifferentArities(t1s, t2s)) {
        return false;
    }

    // Different functor
    if (t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }

    // Unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean checkNegationCompatibility(Term t1g, Term t2g) {
    // Both literals must have the same negation
    if (t1g.isLiteral() && t2g.isLiteral() && 
        ((Literal)t1g).negated() != ((Literal)t2g).negated()) {
        return false;
    }

    // If one term is literal and the other not, the literal should not be negated
    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated()) {
        return false;
    }
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated()) {
        return false;
    }

    return true;
}

private boolean checkAnnotationCompatibility(Term t1g, Term t2g) {
    // If the first term is a predicate and the second not, the first should not have annots 
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation)t1g).hasAnnot()) {
        return false;
    }

    // If both are predicates, the first's annots must be compatible with the second's annots
    if (t1g.hasAnnotation() && t2g.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1g;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2g;
        if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
            return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
        }
    }

    return true;
}

private boolean hasDifferentArities(Predicate t1s, Predicate t2s) {
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || 
        (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return true;
    }
    return t1s.getTermsSize() != t2s.getTermsSize();
}

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    final int ts = t1s.getTermsSize();
    for (int i = 0; i < ts; i++) {
        if (!unifies(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}