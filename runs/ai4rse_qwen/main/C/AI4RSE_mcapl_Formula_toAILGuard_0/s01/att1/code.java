public Guard toAILGuard() {
    if (this instanceof FormulaString) {
        return createGuardFromString((FormulaString) this);
    }
    
    Guard f1t = convertFormulaToGuard(f1);
    Guard f2t = convertFormulaToGuard(f2);
    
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

private Guard convertFormulaToGuard(Formula formula) {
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

private void handleUnsupportedFormulaTypes() {
    Class<?>[] unsupportedTypes = {
        Affects.class, AffectsPos.class, AffectsNeg.class, I.class,
        hera.language.Goal.class, Means.class, Causes.class, PCauses.class,
        SCauses.class, Explains.class, Prevents.class, Intervention.class,
        Exists.class, Forall.class, Gt.class, Geq.class, Must.class,
        May.class, K.class, Consequence.class
    };
    
    for (Class<?> type : unsupportedTypes) {
        if (type.isInstance(this)) {
            System.err.println("THIS FORMULA IS NOT A GUARD");
            break;
        }
    }
}