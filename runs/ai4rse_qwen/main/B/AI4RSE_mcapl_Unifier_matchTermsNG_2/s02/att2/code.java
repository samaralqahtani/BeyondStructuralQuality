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
    // get their values
    Term t1vl = getValueIfNotCluster(t1gv);
    Term t2vl = getValueIfNotCluster(t2gv);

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
        VarTerm t1c = (VarTerm) t1gv.clone();
        VarTerm t2c = (VarTerm) t2gv.clone();
        VarsCluster cluster = new VarsCluster(t1c, t2c, this);
        updateWithVarsCluster(cluster);
        return true;
    }
    return true;
}

private boolean handleT1Variable(VarTerm t1gv, Term t2g) {
    // if t1g is not free, must unify values
    Term t1vl = getValueIfNotCluster(t1gv);
    if (t1vl != null) {
        return t1vl.equals(t2g);
    } else if (!t2g.hasVar(t1gv)) {
        return false;
    }
    return false;
}

private boolean handleT2Variable(Term t1g, VarTerm t2gv) {
    // if t1g is not free, must unify values
    Term t2vl = getValueIfNotCluster(t2gv);
    if (t2vl != null) {
        return matchesNG(t1g, t2vl);
    } else {
        return setVarValue(t2gv, t1g);
    } 
}

private Term getValueIfNotCluster(VarTerm var) {
    Term value = function.get(var);
    if (value instanceof VarsCluster) {
        return null;
    }
    return value;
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
    // Check literals compatibility
    if (!checkLiteralsCompatibility(t1g, t2g)) {
        return false;
    }
    
    // Check annotations compatibility
    if (!checkAnnotationsCompatibility(t1g, t2g)) {
        return false;
    }
    
    Predicate t1s = (Predicate)t1g;
    Predicate t2s = (Predicate)t2g;
    
    // Check arity
    if (!checkArityCompatibility(t1s, t2s)) {
        return false;
    }
    
    // Check functor
    if (t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }

    // unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean checkLiteralsCompatibility(Term t1g, Term t2g) {
    // if both are literal, they must have the same negated
    if (t1g.isLiteral() && t2g.isLiteral() && ((Literal)t1g).negated() != ((Literal)t2g).negated()) {
        return false;
    }
        
    // if one term is literal and the other not, the literal should not be negated
    if (t1g.isLiteral() && !t2g.isLiteral() && ((Literal)t1g).negated()) {
        return false;
    }
    if (t2g.isLiteral() && !t1g.isLiteral() && ((Literal)t2g).negated()) {
        return false;
    }
    
    return true;
}

private boolean checkAnnotationsCompatibility(Term t1g, Term t2g) {
    // if the first term is a predicate and the second not, the first should not have annots 
    if (t1g.hasAnnotation() && !t2g.hasAnnotation() && ((PredicatewAnnotation)t1g).hasAnnot()) {
        return false;
    }
    
    // if both are predicates, the first's annots must be subset of the second's annots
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

private boolean checkArityCompatibility(Predicate t1s, Predicate t2s) {
    // different arities
    if ((t1s.getTerms() == null && t2s.getTerms() != null) || (t1s.getTerms() != null && t2s.getTerms() == null)) {
        return false;
    }
    if (t1s.getTermsSize() != t2s.getTermsSize()) {
        return false;
    }
    
    return true;
}

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    // unify inner terms
    // do not use iterator! (see ListTermImpl class)
    final int ts = t1s.getTermsSize();
    for (int i = 0; i < ts; i++) {
        if (!matchesNG(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}