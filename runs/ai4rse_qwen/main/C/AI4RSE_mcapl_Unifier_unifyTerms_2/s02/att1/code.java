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

    // Both have values, their values should unify
    if (t1vl != null && t2vl != null) {
        return unifies(t1vl, t2vl);
    }
    
    // Only t1 has value, t1's value should unify with var t2
    if (t1vl != null) {
        return unifies(t2gv, t1vl);
    }
    
    // Only t2 has value, t2's value should unify with var t1
    if (t2vl != null) {
        return unifies(t1gv, t2vl);
    }

    // Both are var (not unnamedvar) with no value, like X=Y
    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        VarTerm t1c = (VarTerm) t1gv.clone();
        VarTerm t2c = (VarTerm) t2gv.clone();
        if (!vars_not_varclusters) {
            VarsCluster cluster = new VarsCluster(t1c, t2c, this);
            updateWithVarsCluster(cluster);
        } else {
            setVarValue(t1c, t2c);
        }
    }
    
    return true;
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
    
    // If var has value, must unify values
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
    if (!checkNegationCompatibility(t1g, t2g)) {
        return false;
    }

    // Check annotation compatibility
    if (!checkAnnotationCompatibility(t1g, t2g)) {
        return false;
    }

    return unifyStructures((Predicate) t1g, (Predicate) t2g);
}

private boolean handleNonStructureTerms(Term t1g, Term t2g) {
    if (t1g instanceof VarTerm && ((VarTerm) t1g).getValue() instanceof VarsCluster) {
        VarsCluster cl = (VarsCluster) ((VarTerm) t1g).getValue();
        if (t2g instanceof VarsCluster) {
            AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        } else {
            if (cl.hasValue()) {
                return cl.equals(t2g);
            } else {
                cl.setValue(t2g);
                compose(cl.getVarUnifier());
                return true;
            }
        }
    }
    return t1g.equals(t2g);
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
            if (!pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this)) {
                return false;
            }
        }
    }

    return true;
}

private boolean unifyStructures(Predicate t1s, Predicate t2s) {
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

    // Unify inner terms
    final int ts = t1s.getTermsSize();
    for (int i = 0; i < ts; i++) {
        if (!unifies(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    
    return true;
}