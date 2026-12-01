public Guard toAILGuard() {
    Guard f1Guard = convertToGuard(f1);
    Guard f2Guard = convertToGuard(f2);

    if (this instanceof FormulaString) {
        return createGuardFromString((FormulaString) this);
    }

    if (this instanceof Atom) {
        return f1Guard;
    }

    if (this instanceof Not) {
        return new Guard(Guard.GLogicalOp.not, f1Guard);
    }

    if (this instanceof Or) {
        return new Guard(f1Guard, Guard.GLogicalOp.or, f2Guard);
    }

    if (this instanceof And) {
        return new Guard(f1Guard, Guard.GLogicalOp.and, f2Guard);
    }

    if (this instanceof Impl) {
        return new Guard(new Guard(Guard.GLogicalOp.not, f1Guard), Guard.GLogicalOp.or, f2Guard);
    }

    if (isInvalidGuardType()) {
        System.err.println("THIS FORMULA IS NOT A GUARD");
    }

    return null;
}

private Guard convertToGuard(Formula formula) {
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

private boolean isInvalidGuardType() {
    return this instanceof Affects || this instanceof AffectsPos || this instanceof AffectsNeg ||
           this instanceof I || this instanceof hera.language.Goal || this instanceof Means ||
           this instanceof Causes || this instanceof PCauses || this instanceof SCauses ||
           this instanceof Explains || this instanceof Prevents || this instanceof Intervention ||
           this instanceof Exists || this instanceof Forall || this instanceof Gt ||
           this instanceof Geq || this instanceof Must || this instanceof May ||
           this instanceof K || this instanceof Consequence;
}