public Guard toAILGuard() {
    if (this instanceof FormulaString) {
        return createGuardFromString((FormulaString) this);
    }
    
    if (this instanceof Atom) {
        return getF1Guard();
    }
    
    if (this instanceof Not) {
        return new Guard(Guard.GLogicalOp.not, getF1Guard());
    }
    
    if (this instanceof Or) {
        return new Guard(getF1Guard(), Guard.GLogicalOp.or, getF2Guard());
    }
    
    if (this instanceof And) {
        return new Guard(getF1Guard(), Guard.GLogicalOp.and, getF2Guard());
    }
    
    if (this instanceof Impl) {
        return new Guard(
            new Guard(Guard.GLogicalOp.not, getF1Guard()), 
            Guard.GLogicalOp.or, 
            getF2Guard()
        );
    }
    
    handleInvalidGuardFormula();
    return null;
}

private Guard getF1Guard() {
    if (f1 == null) return null;
    
    if (f1 instanceof FormulaString) {
        return createGuardFromString((FormulaString) f1);
    } else {
        return f1.toAILGuard();
    }
}

private Guard getF2Guard() {
    if (f2 == null) return null;
    
    if (f2 instanceof FormulaString) {
        return createGuardFromString((FormulaString) f2);
    } else {
        return f2.toAILGuard();
    }
}

private Guard createGuardFromString(FormulaString formulaString) {
    return new Guard(new GBelief(new Predicate(formulaString.getString())));
}

private void handleInvalidGuardFormula() {
    // A lot of formulae shouldn't appear in these guard expressions.
    // Only and, or and not.
    if (isInvalidGuardType()) {
        System.err.println("THIS FORMULA IS NOT A GUARD");
    }
}

private boolean isInvalidGuardType() {
    return this instanceof Affects || this instanceof AffectsPos || this instanceof AffectsNeg ||
           this instanceof I || this instanceof hera.language.Goal || this instanceof Means ||
           this instanceof Causes || this instanceof PCauses || this instanceof SCauses ||
           this instanceof Explains || this instanceof Prevents || this instanceof Intervention ||
           this instanceof Exists || this instanceof Forall || this instanceof Gt ||
           this instanceof Geq || this instanceof Must || this instanceof May ||
           this instanceof K || this instanceof Consequence;
}