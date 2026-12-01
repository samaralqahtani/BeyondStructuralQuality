public boolean matchTerms(Term t1g, Term t2g) {
    if (t2g.isGround()) {
        return t1g.equals(t2g);
    }

    if (t2g.isArithExpr()) {
        t2g = (Term) t2g.clone();
        t2g.apply(this);
    }

    if (t2g.isVar()) {
        return handleVarCase(t1g, (VarTerm) t2g);
    }

    if (!t1g.isPredicate() || !t2g.isPredicate()) {
        return t1g.equals(t2g);
    }

    if (!isCompatibleLiteral(t1g, t2g)) {
        return false;
    }

    if (!isCompatibleAnnotation(t1g, t2g)) {
        return false;
    }

    return unifyPredicates((Predicate) t1g, (Predicate) t2g);
}

private boolean handleVarCase(Term t1g, VarTerm t2gv) {
    Term t2vl = function.get(t2gv);
    if (t2vl != null && !(t2vl instanceof VarsCluster)) {
        return matches(t1g, t2vl);
    } else {
        return setVarValue(t2gv, t1g);
    }
}

private boolean isCompatibleLiteral(Term t1g, Term t2g) {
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

private boolean isCompatibleAnnotation(Term t1g, Term t2g) {
    if (!t1g.hasAnnotation()) {
        return true;
    }
    
    if (!t2g.hasAnnotation()) {
        return !((PredicatewAnnotation)t1g).hasAnnot();
    }
    
    PredicatewAnnotation pwa1 = (PredicatewAnnotation) t1g;
    PredicatewAnnotation pwa2 = (PredicatewAnnotation) t2g;
    
    if (pwa1.hasAnnot() && pwa2.hasAnnot()) {
        return pwa1.getAnnot().compatibleAnnotations(pwa2.getAnnot(), this);
    }
    
    return true;
}

private boolean unifyPredicates(Predicate t1s, Predicate t2s) {
    if (!haveCompatibleTerms(t1s, t2s)) {
        return false;
    }

    if (t1s.getFunctor() != null && 
        !t1s.getFunctor().equals(t2s.getFunctor())) {
        return false;
    }

    return unifyTermArguments(t1s, t2s);
}

private boolean haveCompatibleTerms(Predicate t1s, Predicate t2s) {
    boolean t1HasTerms = t1s.getTerms() != null;
    boolean t2HasTerms = t2s.getTerms() != null;
    
    if (t1HasTerms != t2HasTerms) {
        return false;
    }
    
    return t1s.getTermsSize() == t2s.getTermsSize();
}

private boolean unifyTermArguments(Predicate t1s, Predicate t2s) {
    final int termsSize = t1s.getTermsSize();
    for (int i = 0; i < termsSize; i++) {
        if (!matches(t1s.getTerm(i), t2s.getTerm(i))) {
            return false;
        }
    }
    return true;
}