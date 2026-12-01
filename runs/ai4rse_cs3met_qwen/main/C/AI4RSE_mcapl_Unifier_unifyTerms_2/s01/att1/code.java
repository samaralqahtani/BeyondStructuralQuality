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
    Term t1vl = getValueIfNotCluster(function.get(t1gv));
    Term t2vl = getValueIfNotCluster(function.get(t2gv));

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
        handleVariableClustering(t1gv, t2gv);
    }
    
    return true;
}

private Term getValueIfNotCluster(Term term) {
    if (term instanceof VarsCluster) {
        return null;
    }
    return term;
}

private void handleVariableClustering(VarTerm t1gv, VarTerm t2gv) {
    VarTerm t1c = (VarTerm) t1gv.clone();
    VarTerm t2c = (VarTerm) t2gv.clone();
    
    if (!vars_not_varclusters) {
        VarsCluster cluster = new VarsCluster(t1c, t2c, this);
        updateWithVarsCluster(cluster);
    } else {
        setVarValue(t1c, t2c);
    }
}

private boolean unifyVariableWithTerm(VarTerm varTerm, Term term) {
    Term varValue = function.get(varTerm);
    
    // If variable has a value (and it's not a cluster), unify with that value
    if (varValue != null && !(varValue instanceof VarsCluster)) {
        return unifies(varValue, term);
    } 
    // If variable doesn't occur in term, bind it
    else if (!term.hasVar(varTerm)) {
        return setVarValue(varTerm, term);
    }
    
    return false;
}

private boolean unifyNonVariableTerms(Term t1g, Term t2g) {
    // Handle non-structure terms or special VarTerm case
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return handleSpecialCases(t1g, t2g);
    }

    // Check compatibility for literals
    if (!areLiteralsCompatible(t1g, t2g)) {
        return false;
    }

    // Check annotation compatibility
    if (!areAnnotationsCompatible(t1g, t2g)) {
        return false;
    }

    // Cast to predicates and check structural compatibility
    Predicate t1s = (Predicate) t1g;
    Predicate t2s = (Predicate) t2g;

    if (!haveSameArity(t1s, t2s) || !haveSameFunctor(t1s, t2s)) {
        return false;
    }

    // Unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean handleSpecialCases(Term t1g, Term t2g) {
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

private boolean areLiteralsCompatible(Term t1g, Term t2g) {
    // Both literals must have same negation
    if (t1g.isLiteral() && t2g.isLiteral() && 
        ((Literal)t1g).negated() != ((Literal)t2g).negated()) {
        return false;
    }

    // If one is literal and other isn't, literal must not be negated
    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated()) {
        return false;
    }
    
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated()) {
        return false;
    }
    
    return true;
}

private boolean areAnnotationsCompatible(Term t1g, Term t2g) {
    // If t1 has annotations but t2 doesn't, t1 shouldn't have actual annotations
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation)t1g).hasAnnot()) {
        return false;
    }

    // If both have annotations, check compatibility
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

private boolean haveSameArity(Predicate t1s, Predicate t2s) {
    return (t1s.getTerms() == null && t2s.getTerms() == null) ||
           (t1s.getTerms() != null && t2s.getTerms() != null && 
            t1s.getTermsSize() == t2s.getTermsSize());
}

private boolean haveSameFunctor(Predicate t1s, Predicate t2s) {
    return t1s.getFunctor() == null || 
           t1s.getFunctor().equals(t2s.getFunctor());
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