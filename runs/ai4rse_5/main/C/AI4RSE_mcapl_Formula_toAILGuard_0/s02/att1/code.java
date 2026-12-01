private static final Class<?>[] UNSUPPORTED_GUARD_TYPES = {
	Affects.class,
	AffectsPos.class,
	AffectsNeg.class,
	I.class,
	hera.language.Goal.class,
	Means.class,
	Causes.class,
	PCauses.class,
	SCauses.class,
	Explains.class,
	Prevents.class,
	Intervention.class,
	Exists.class,
	Forall.class,
	Gt.class,
	Geq.class,
	Must.class,
	May.class,
	K.class,
	Consequence.class
};

public Guard toAILGuard() {
	Guard leftGuard = toOperandGuard(f1);
	Guard rightGuard = toOperandGuard(f2);

	if (this instanceof FormulaString) {
		return toBeliefGuard((FormulaString) this);
	}
	if (this instanceof Atom) {
		return leftGuard;
	}
	if (this instanceof Not) {
		return new Guard(Guard.GLogicalOp.not, leftGuard);
	}
	if (this instanceof Or) {
		return new Guard(leftGuard, Guard.GLogicalOp.or, rightGuard);
	}
	if (this instanceof And) {
		return new Guard(leftGuard, Guard.GLogicalOp.and, rightGuard);
	}
	if (this instanceof Impl) {
		Guard negatedAntecedent = new Guard(Guard.GLogicalOp.not, leftGuard);
		return new Guard(negatedAntecedent, Guard.GLogicalOp.or, rightGuard);
	}

	reportUnsupportedGuardType();
	return null;
}

private Guard toOperandGuard(Formula formula) {
	if (formula == null) {
		return null;
	}
	if (formula instanceof FormulaString) {
		return toBeliefGuard((FormulaString) formula);
	}
	return formula.toAILGuard();
}

private Guard toBeliefGuard(FormulaString formula) {
	return new Guard(new GBelief(new Predicate(formula.getString())));
}

private void reportUnsupportedGuardType() {
	for (Class<?> unsupportedType : UNSUPPORTED_GUARD_TYPES) {
		if (unsupportedType.isInstance(this)) {
			System.err.println("THIS FORMULA IS NOT A GUARD");
		}
	}
}