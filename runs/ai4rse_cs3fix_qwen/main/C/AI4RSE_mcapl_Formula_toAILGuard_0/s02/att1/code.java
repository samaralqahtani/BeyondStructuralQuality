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
    
    handleUnsupportedFormulaTypes();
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

private void handleUnsupportedFormulaTypes() {
    if (isUnsupportedGuardFormula(this)) {
        System.err.println("THIS FORMULA IS NOT A GUARD");
    }
}

private boolean isUnsupportedGuardFormula(Formula formula) {
    return formula instanceof Affects || formula instanceof AffectsPos || formula instanceof AffectsNeg ||
           formula instanceof I || formula instanceof hera.language.Goal || formula instanceof Means ||
           formula instanceof Causes || formula instanceof PCauses || formula instanceof SCauses ||
           formula instanceof Explains || formula instanceof Prevents || formula instanceof Intervention ||
           formula instanceof Exists || formula instanceof Forall || formula instanceof Gt ||
           formula instanceof Geq || formula instanceof Must || formula instanceof May ||
           formula instanceof K || formula instanceof Consequence;
}