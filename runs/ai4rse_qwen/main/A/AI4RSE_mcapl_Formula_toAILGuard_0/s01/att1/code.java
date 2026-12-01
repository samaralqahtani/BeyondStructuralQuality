public Guard toAILGuard() {
    if (this instanceof FormulaString) {
        return createGuardFromFormulaString((FormulaString) this);
    }
    
    Guard f1t = processFormula(f1);
    Guard f2t = processFormula(f2);
    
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

private Guard processFormula(Formula formula) {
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
    final Set<Class<?>> invalidTypes = Set.of(
        Affects.class, AffectsPos.class, AffectsNeg.class, I.class, 
        hera.language.Goal.class, Means.class, Causes.class, PCauses.class, 
        SCauses.class, Explains.class, Prevents.class, Intervention.class, 
        Exists.class, Forall.class, Gt.class, Geq.class, Must.class, 
        May.class, K.class, Consequence.class
    );
    
    if (invalidTypes.contains(this.getClass())) {
        System.err.println("THIS FORMULA IS NOT A GUARD");
    }
}