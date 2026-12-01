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

private Term getValueIfNotCluster(VarTerm var) {
    Term value = function.get(var);
    if (value instanceof VarsCluster) {
        return null;
    }
    return value;
}

private boolean unifyVarWithNonVar(VarTerm var, Term nonVar) {
    Term varValue = getValueIfNotCluster(var);
    
    // If var has value, unify values
    if (varValue != null) {
        return unifies(varValue, nonVar);
    } 
    
    // Check if var occurs in nonVar
    if (!nonVar.hasVar(var)) {
        return setVarValue(var, nonVar);
    }
    
    return false;
}

private boolean unifyNonVariables(Term t1g, Term t2g) {
    // Handle case where terms are not predicates
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return handleNonPredicateCase(t1g, t2g);
    }

    // Both terms are structures/predicates
    if (!validatePredicateCompatibility(t1g, t2g)) {
        return false;
    }

    Predicate t1s = (Predicate) t1g;
    Predicate t2s = (Predicate) t2g;

    // Check compatibility
    if (!areAritiesCompatible(t1s, t2s) || !areFunctorsCompatible(t1s, t2s)) {
        return false;
    }

    // Unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean handleNonPredicateCase(Term t1g, Term t2g) {
    if (t1g instanceof VarTerm && ((VarTerm) t1g).getValue() instanceof VarsCluster) {
        return handleVarsClusterCase((VarTerm) t1g, t2g);
    }
    return t1g.equals(t2g);
}

private boolean handleVarsClusterCase(VarTerm varTerm, Term otherTerm) {
    VarsCluster cl = (VarsCluster) varTerm.getValue();
    if (otherTerm instanceof VarsCluster) {
        AJPFLogger.warning(logname, "Warning unifying two vars clusters");
        return true; // Assuming we want to continue after logging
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

private boolean validatePredicateCompatibility(Term t1g, Term t2g) {
    // Check literal negation compatibility
    if (t1g.isLiteral() && t2g.isLiteral() && 
        ((Literal)t1g).negated() != ((Literal)t2g).negated()) {
        return false;
    }

    // Check mixed literal/non-literal compatibility
    if (isNegatedLiteralIncompatible(t1g, t2g) || isNegatedLiteralIncompatible(t2g, t1g)) {
        return false;
    }

    // Check annotation compatibility
    return areAnnotationsCompatible(t1g, t2g);
}

private boolean isNegatedLiteralIncompatible(Term literalTerm, Term nonLiteralTerm) {
    return literalTerm.isLiteral() && !nonLiteralTerm.isLiteral() && ((Literal)literalTerm).negated();
}

private boolean areAnnotationsCompatible(Term t1g, Term t2g) {
    // Check annotation compatibility
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && 
        ((PredicatewAnnotation)t1g).hasAnnot()) {
        return false;
    }

    // Check compatible annotations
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

private boolean areAritiesCompatible(Predicate t1s, Predicate t2s) {
    boolean t1HasTerms = t1s.getTerms() != null;
    boolean t2HasTerms = t2s.getTerms() != null;
    
    if (t1HasTerms != t2HasTerms) {
        return false;
    }
    
    return t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean areFunctorsCompatible(Predicate t1s, Predicate t2s) {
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