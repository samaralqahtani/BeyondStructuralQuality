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

private void handleVarToVarUnification(VarTerm t1, VarTerm t2) {
    VarTerm t1c = (VarTerm) t1.clone();
    VarTerm t2c = (VarTerm) t2.clone();
    
    if (!vars_not_varclusters) {
        VarsCluster cluster = new VarsCluster(t1c, t2c, this);
        updateWithVarsCluster(cluster);
    } else {
        setVarValue(t1c, t2c);
    }
}

private boolean unifyVarWithNonVar(VarTerm varTerm, Term nonVarTerm) {
    Term varValue = function.get(varTerm);
    
    // If var has value, unify values
    if (varValue != null && !(varValue instanceof VarsCluster)) {
        return unifies(varValue, nonVarTerm);
    } 
    // If var doesn't occur in nonVarTerm, bind them
    else if (!nonVarTerm.hasVar(varTerm)) {
        return setVarValue(varTerm, nonVarTerm);
    }
    
    return false;
}

private boolean unifyNonVariables(Term t1g, Term t2g) {
    // Handle case where terms are not predicates
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return handleNonPredicateCase(t1g, t2g);
    }

    // Check literals compatibility
    if (!checkLiteralsCompatibility(t1g, t2g)) {
        return false;
    }

    // Check annotations compatibility
    if (!checkAnnotationsCompatibility(t1g, t2g)) {
        return false;
    }

    // Unify predicate structures
    return unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private boolean handleNonPredicateCase(Term t1g, Term t2g) {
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

private boolean checkLiteralsCompatibility(Term t1g, Term t2g) {
    // Both literals with different negation
    if (t1g.isLiteral() && t2g.isLiteral() && 
        ((Literal)t1g).negated() != ((Literal)t2g).negated()) {
        return false;
    }

    // One literal, one not - negated literal not allowed
    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated()) {
        return false;
    }
    
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated()) {
        return false;
    }

    return true;
}

private boolean checkAnnotationsCompatibility(Term t1g, Term t2g) {
    // First has annotation but second doesn't
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation)t1g).hasAnnot()) {
        return false;
    }

    // Both have annotations - check compatibility
    if (t1g.hasAnnotation() && t2g.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1g;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2g;
        if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
            return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
        }
    }

    return true;
}

private boolean unifyPredicates(Predicate t1s, Predicate t2s) {
    // Check arity compatibility
    if (!haveCompatibleArities(t1s, t2s)) {
        return false;
    }

    // Check functor compatibility
    if (!haveCompatibleFunctors(t1s, t2s)) {
        return false;
    }

    // Unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean haveCompatibleArities(Predicate t1s, Predicate t2s) {
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || 
        (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }
    
    return t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean haveCompatibleFunctors(Predicate t1s, Predicate t2s) {
    return t1s.getFunctor() == null || t1s.getFunctor().equals(t2s.getFunctor());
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