public boolean matchTermsNG(Term t1g, Term t2g) {
    // if args are expressions, apply them and use their values
    if (t2g.isArithExpr()) {
        t2g = (Term) t2g.clone();
        t2g.apply(this);
    }

    // Handle variable cases
    if (t1g.isVar() && t2g.isVar()) {
        return handleBothVariables((VarTerm) t1g, (VarTerm) t2g);
    }
    
    if (t1g.isVar()) {
        return handleT1Variable((VarTerm) t1g, t2g);
    }
    
    if (t2g.isVar()) {
        return handleT2Variable(t1g, (VarTerm) t2g);
    }

    // Both terms are not vars
    return handleNonVariableTerms(t1g, t2g);
}

private boolean handleBothVariables(VarTerm t1gv, VarTerm t2gv) {
    Term t1vl = getVarValue(t1gv);
    Term t2vl = getVarValue(t2gv);

    // both have value, their values should unify
    if (t1vl != null && t2vl != null) {
        return matchesNG(t1vl, t2vl);
    }
    
    // only t1 has value, t1's value should unify with var t2
    if (t1vl != null) {
        return false;
    }
    
    // only t2 has value, t2's value should unify with var t1
    if (t2vl != null) {
        return matchesNG(t1gv, t2vl);
    }

    // both are var (not unnamedvar) with no value, like X=Y
    // we must ensure that these vars will form a cluster
    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        createAndAddVarsCluster(t1gv, t2gv);
        return true;
    }
    
    return true;
}

private Term getVarValue(VarTerm var) {
    Term value = function.get(var);
    // if the variable value is a var cluster, it means it has no value
    return (value instanceof VarsCluster) ? null : value;
}

private void createAndAddVarsCluster(VarTerm t1gv, VarTerm t2gv) {
    VarTerm t1c = (VarTerm) t1gv.clone();
    VarTerm t2c = (VarTerm) t2gv.clone();
    VarsCluster cluster = new VarsCluster(t1c, t2c, this);
    updateWithVarsCluster(cluster);
}

private boolean handleT1Variable(VarTerm t1gv, Term t2g) {
    Term t1vl = getVarValue(t1gv);
    if (t1vl != null && !(t1vl instanceof VarsCluster)) {
        return t1vl.equals(t2g);
    }
    return false;
}

private boolean handleT2Variable(Term t1g, VarTerm t2gv) {
    Term t2vl = getVarValue(t2gv);
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matchesNG(t1g, t2vl);
    } else {
        return setVarValue(t2gv, t1g);
    }
}

private boolean handleNonVariableTerms(Term t1g, Term t2g) {
    // if any of the terms is not a structure (is a number or a
    // string), they must be equal
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    // both terms are structures
    return handleStructureTerms(t1g, t2g);
}

private boolean handleStructureTerms(Term t1g, Term t2g) {
    return validateLiterals(t1g, t2g) && 
           validateAnnotations(t1g, t2g) && 
           unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private boolean validateLiterals(Term t1g, Term t2g) {
    Literal l1 = (t1g.isLiteral()) ? (Literal) t1g : null;
    Literal l2 = (t2g.isLiteral()) ? (Literal) t2g : null;
    
    // if both are literal, they must have the same negated
    if (l1 != null && l2 != null && l1.negated() != l2.negated()) {
        return false;
    }
        
    // if one term is literal and the other not, the literal should not be negated
    if (l1 != null && l2 == null && l1.negated()) {
        return false;
    }
    if (l2 != null && l1 == null && l2.negated()) {
        return false;
    }
    
    return true;
}

private boolean validateAnnotations(Term t1g, Term t2g) {
    boolean hasAnnot1 = t1g.hasAnnotation() && ((PredicatewAnnotation) t1g).hasAnnot();
    boolean hasAnnot2 = t2g.hasAnnotation() && ((PredicatewAnnotation) t2g).hasAnnot();
    
    // if the first term is a predicate and the second not, the first should not have annots 
    if (hasAnnot1 && !hasAnnot2) {
        return false;
    }
    
    // if both are predicates, the first's annots must be compatible with the second's annots
    if (hasAnnot1 && hasAnnot2) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1g;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2g;
        if (!pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this)) {
            return false;
        }
    }
    
    return true;
}

private boolean unifyPredicates(Predicate t1s, Predicate t2s) {
    // different arities
    if (!haveSameArity(t1s, t2s)) {
        return false;
    }
    
    // different functor
    if (t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }

    // unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean haveSameArity(Predicate t1s, Predicate t2s) {
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || 
        (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }
    return t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    // do not use iterator! (see ListTermImpl class)
    final int ts = t1s.getTermsSize();
    for (int i = 0; i < ts; i++) {
        if (!matchesNG(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}