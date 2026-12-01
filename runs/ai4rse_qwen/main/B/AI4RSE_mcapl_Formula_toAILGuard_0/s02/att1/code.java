public Guard toAILGuard() {
    if (this instanceof FormulaString) {
        return createGuardFromString((FormulaString) this);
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
        return createGuardFromString((FormulaString) formula);
    }
    
    return formula.toAILGuard();
}

private Guard createGuardFromString(FormulaString formulaString) {
    return new Guard(new GBelief(new Predicate(formulaString.getString())));
}

private void handleInvalidGuardFormula() {
    // A lot of formulae shouldn't appear in these guard expressions.
    // Only and, or and not.
    System.err.println("THIS FORMULA IS NOT A GUARD");
}