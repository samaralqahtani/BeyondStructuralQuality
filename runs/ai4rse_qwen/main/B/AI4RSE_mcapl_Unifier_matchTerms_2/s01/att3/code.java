public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }
    
    // if args are expressions, apply them and use their values
    if (t2g.isArithExpr()) {
        t2g = (Term) t2g.clone();
        t2g.apply(this);
    }

    // t2 is var that doesn't occur in t1
    if (t2g.isVar()) {
        return handleVariableCase((VarTerm) t2g, t1g);
    }

    // both terms are not vars
    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    // both terms are structures
    return unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private boolean handleVariableCase(VarTerm t2gv, Term t1g) {
    Term t2vl = function.get(t2gv);
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matches(t1g, t2vl);
    } else {
        return setVarValue(t2gv, t1g);
    }
}

private boolean checkLiteralCompatibility(Term t1g, Term t2g) {
    boolean t1IsLiteral = t1g.isLiteral();
    boolean t2IsLiteral = t2g.isLiteral();
    
    if (t1IsLiteral && t2IsLiteral) {
        return ((Literal)t1g).negated() == ((Literal)t2g).negated();
    }
    
    if (t1IsLiteral && !t2IsLiteral) {
        return !((Literal)t1g).negated();
    }
    
    if (t2IsLiteral && !t1IsLiteral) {
        return !((Literal)t2g).negated();
    }
    
    return true;
}

private boolean checkAnnotationCompatibility(Term t1g, Term t2g) {
    if (!t1g.hasAnnotation()) {
        return true;
    }
    
    boolean t1HasAnnot = ((PredicatewAnnotation)t1g).hasAnnot();
    boolean t2HasAnnot = t2g.hasAnnotation() && ((PredicatewAnnotation)t2g).hasAnnot();
    
    // if the first term is a predicate and the second not, the first should not have annots 
    if (!t2g.hasAnnotation()) {
        return !t1HasAnnot;
    }
    
    // if both are predicates, the first's annots must be compatible with the second's annots
    if (t1HasAnnot && t2HasAnnot) {
        return ((PredicatewAnnotation)t1g).getAnnot()
                 .compatibleAnnotations(((PredicatewAnnotation)t2g).getAnnot(), this);
    }
    
    return true;
}

private boolean unifyPredicates(Predicate t1s, Predicate t2s) {
    // Check basic structural compatibility
    if (!checkStructuralCompatibility(t1s, t2s)) {
        return false;
    }
    
    // Check semantic compatibility
    if (!checkSemanticCompatibility(t1s, t2s)) {
        return false;
    }

    // unify inner terms
    return unifyInnerTerms(t1s, t2s);
}

private boolean checkStructuralCompatibility(Predicate t1s, Predicate t2s) {
    // different arities
    if ((t1s.getTerms() == null) != (t2s.getTerms() == null)) {
        return false;
    }
    
    if (t1s.getTermsSize() != t2s.getTermsSize()) {
        return false;
    }
    
    // different functor
    if (t1s.getFunctor() != null && !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }
    
    return true;
}

private boolean checkSemanticCompatibility(Predicate t1s, Predicate t2s) {
    return checkLiteralCompatibility(t1s, t2s) && 
           checkAnnotationCompatibility(t1s, t2s);
}

private boolean unifyInnerTerms(Predicate t1s, Predicate t2s) {
    final int ts = t1s.getTermsSize();
    for (int i = 0; i < ts; i++) {
        if (!matches(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}