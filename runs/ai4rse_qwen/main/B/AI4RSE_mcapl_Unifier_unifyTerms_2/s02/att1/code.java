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

private boolean unifyVariableWithTerm(VarTerm varTerm, Term term) {
    Term varValue = function.get(varTerm);
    
    // If variable has a value (and it's not a cluster), unify with that value
    if (varValue != null && !(varValue instanceof VarsCluster)) {
        return unifies(varValue, term);
    } 
    // If variable doesn't occur in term, bind it to the term
    else if (!term.hasVar(varTerm)) {
        return setVarValue(varTerm, term);
    }
    
    return false;
}

private boolean unifyNonVariableTerms(Term t1g, Term t2g) {
    // Handle case where t1g is a VarTerm with VarsCluster value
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
    Predicate t1s = (Predicate) t1g;
    Predicate t2s = (Predicate) t2g;

    // Check arity
    if (t1s.getTermsSize() != t2s.getTermsSize()) {
        return false;
    }

    // Check functor
    if (t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }

    // Unify each argument
    for (int i = 0; i < t1s.getTermsSize(); i++) {
        if (!unifies(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }

    return true;
}

private boolean handleVarsClusterCase(VarTerm varTerm, Term otherTerm) {
    VarsCluster cl = (VarsCluster) varTerm.getValue();
    if (otherTerm instanceof VarsCluster) {
        AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        return true; // Assuming we want to continue in this case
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
    if (t1g.isLiteral() && t2g.isLiteral() && 
        ((Literal)t1g).negated() != ((Literal)t2g).negated()) {
        return false;
    }

    // Check mixed literal/non-literal compatibility
    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated()) {
        return false;
    }
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated()) {
        return false;
    }

    // Check annotation compatibility
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation)t1g).hasAnnot()) {
        return false;
    }

    // Check predicate annotation compatibility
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