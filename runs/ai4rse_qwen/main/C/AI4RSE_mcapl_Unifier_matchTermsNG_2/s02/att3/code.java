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
    Term t1vl = getValueFromFunction(t1gv);
    Term t2vl = getValueFromFunction(t2gv);

    // both have value, their values should unify
    if (t1vl != null && t2vl != null) {
        return matchesNG(t1vl, t2vl);
    }
    
    // only t1 has value
    if (t1vl != null) {
        return false;
    }
    
    // only t2 has value
    if (t2vl != null) {
        return matchesNG(t1gv, t2vl);
    }

    // both are var with no value
    if (!t1gv.isUnnamedVar() && !t2gv.isUnnamedVar()) {
        createVariableCluster(t1gv, t2gv);
    }
    
    return true;
}

private boolean handleT1Variable(VarTerm t1gv, Term t2g) {
    Term t1vl = getValueFromFunction(t1gv);
    
    if (t1vl != null && !(t1vl instanceof VarsCluster)) {
        return t1vl.equals(t2g);
    }
    
    return false;
}

private boolean handleT2Variable(Term t1g, VarTerm t2gv) {
    Term t2vl = getValueFromFunction(t2gv);
    
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matchesNG(t1g, t2vl);
    }
    
    return setVarValue(t2gv, t1g);
}

private boolean handleNonVariableTerms(Term t1g, Term t2g) {
    // if any term is not a structure, they must be equal
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    // both terms are structures
    return handleStructureTerms((Predicate) t1g, (Predicate) t2g);
}

private boolean handleStructureTerms(Predicate t1s, Predicate t2s) {
    // Check compatibility conditions
    if (!checkLiteralCompatibility(t1s, t2s)) {
        return false;
    }
    
    if (!checkAnnotationCompatibility(t1s, t2s)) {
        return false;
    }
    
    // Check structural equality
    if (!checkStructuralEquality(t1s, t2s)) {
        return false;
    }

    // Unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean checkLiteralCompatibility(Predicate t1s, Predicate t2s) {
    // Both literals with different negation
    if (t1s.isLiteral() && t2s.isLiteral() && 
        ((Literal)t1s).negated() != ((Literal)t2s).negated()) {
        return false;
    }
    
    // One literal negated, other not structure
    if (t1s.isLiteral() && !t2s.isLiteral() && ((Literal)t1s).negated()) {
        return false;
    }
    
    if (t2s.isLiteral() && !t1s.isLiteral() && ((Literal)t2s).negated()) {
        return false;
    }
    
    return true;
}

private boolean checkAnnotationCompatibility(Predicate t1s, Predicate t2s) {
    if (t1s.hasAnnotation() && !t2s.hasAnnotation() && 
        ((PredicatewAnnotation)t1s).hasAnnot()) {
        return false;
    }
    
    if (t1s.hasAnnotation() && t2s.hasAnnotation()) {
        PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1s;
        PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2s;
        
        if (pwa1.hasAnnot() && pwa2.hasAnnot() && 
            !pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this)) {
            return false;
        }
    }
    
    return true;
}

private boolean checkStructuralEquality(Predicate t1s, Predicate t2s) {
    // Check arity
    if (t1s.getTermsSize() != t2s.getTermsSize()) {
        return false;
    }
    
    // Check functor
    if (t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }
    
    return true;
}

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    final int termsSize = t1s.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!matchesNG(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}

private Term getValueFromFunction(VarTerm varTerm) {
    Term value = function.get(varTerm);
    if (value instanceof VarsCluster) {
        return null;
    }
    return value;
}

private void createVariableCluster(VarTerm t1gv, VarTerm t2gv) {
    VarTerm t1c = (VarTerm) t1gv.clone();
    VarTerm t2c = (VarTerm) t2gv.clone();
    VarsCluster cluster = new VarsCluster(t1c, t2c, this);
    updateWithVarsCluster(cluster);
}