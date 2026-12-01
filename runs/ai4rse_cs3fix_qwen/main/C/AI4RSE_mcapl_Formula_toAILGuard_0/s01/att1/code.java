public Guard toAILGuard() {
    if (this instanceof FormulaString) {
        return createGuardFromFormulaString((FormulaString) this);
    }
    
    Guard f1t = convertSubformula(f1);
    Guard f2t = convertSubformula(f2);
    
    if (this instanceof Atom) {
        return f1t;
    }
    
    if (this instanceof Not) {
        return new Guard(Guard.GLogicalOp.not, f1t);
    }
    
    if (this instanceof Or) {
        return new Guard(f1t, Guard.GLogicalOp.or, f2t);
    }
    
    if (this instanceof And) {
        return new Guard(f1t, Guard.GLogicalOp.and, f2t);
    }
    
    if (this instanceof Impl) {
        return new Guard(new Guard(Guard.GLogicalOp.not, f1t), Guard.GLogicalOp.or, f2t);
    }
    
    handleInvalidGuardFormula();
    return null;
}

private Guard convertSubformula(Formula formula) {
    if (formula == null) {
        return null;
    }
    
    if (formula instanceof FormulaString) {
        return createGuardFromFormulaString((FormulaString) formula);
    }
    
    return formula.toAILGuard();
}

private Guard createGuardFromFormulaString(FormulaString formulaString) {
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