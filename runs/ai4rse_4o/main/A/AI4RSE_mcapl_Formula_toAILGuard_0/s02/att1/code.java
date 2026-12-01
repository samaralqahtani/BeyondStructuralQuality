public Guard toAILGuard() {
    Guard f1t = convertToGuard(f1);
    Guard f2t = convertToGuard(f2);

    if (this instanceof FormulaString) {
        return createGuardFromFormulaString((FormulaString) this);
    }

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

    if (isInvalidGuardType()) {
        System.err.println("THIS FORMULA IS NOT A GUARD");
    }

    return null;
}

private Guard convertToGuard(Object formula) {
    if (formula == null) {
        return null;
    }
    if (formula instanceof FormulaString) {
        return createGuardFromFormulaString((FormulaString) formula);
    }
    if (formula instanceof GuardConvertible) { // Assuming GuardConvertible is an interface for objects with toAILGuard()
        return ((GuardConvertible) formula).toAILGuard();
    }
    return null;
}

private Guard createGuardFromFormulaString(FormulaString formulaString) {
    return new Guard(new GBelief(new Predicate(formulaString.getString())));
}

private boolean isInvalidGuardType() {
    return this instanceof Affects ||
           this instanceof AffectsPos ||
           this instanceof AffectsNeg ||
           this instanceof I ||
           this instanceof hera.language.Goal ||
           this instanceof Means ||
           this instanceof Causes ||
           this instanceof PCauses ||
           this instanceof SCauses ||
           this instanceof Explains ||
           this instanceof Prevents ||
           this instanceof Intervention ||
           this instanceof Exists ||
           this instanceof Forall ||
           this instanceof Gt ||
           this instanceof Geq ||
           this instanceof Must ||
           this instanceof May ||
           this instanceof K ||
           this instanceof Consequence;
}