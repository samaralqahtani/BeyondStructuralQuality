private static final Class<?>[] NON_GUARD_FORMULA_TYPES = {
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
	Guard leftGuard = toAILGuard(f1);
	Guard rightGuard = toAILGuard(f2);

	if (this instanceof FormulaString) {
		return beliefGuard((FormulaString) this);
	}
	if (this instanceof Atom) {
		return leftGuard;
	}
	if (this instanceof Not) {
		return new Guard(Guard.GLogicalOp.not, leftGuard);
	}
	if (this instanceof Or) {
		return binaryGuard(leftGuard, Guard.GLogicalOp.or, rightGuard);
	}
	if (this instanceof And) {
		return binaryGuard(leftGuard, Guard.GLogicalOp.and, rightGuard);
	}
	if (this instanceof Impl) {
		Guard negatedAntecedent = new Guard(Guard.GLogicalOp.not, leftGuard);
		return binaryGuard(negatedAntecedent, Guard.GLogicalOp.or, rightGuard);
	}

	reportNonGuardFormula();
	return null;
}

private static Guard toAILGuard(Formula formula) {
	if (formula == null) {
		return null;
	}
	if (formula instanceof FormulaString) {
		return beliefGuard((FormulaString) formula);
	}
	return formula.toAILGuard();
}

private static Guard beliefGuard(FormulaString formula) {
	Predicate predicate = new Predicate(formula.getString());
	return new Guard(new GBelief(predicate));
}

private static Guard binaryGuard(
		Guard left,
		Guard.GLogicalOp operator,
		Guard right) {
	return new Guard(left, operator, right);
}

private void reportNonGuardFormula() {
	for (Class<?> formulaType : NON_GUARD_FORMULA_TYPES) {
		if (formulaType.isInstance(this)) {
			System.err.println("THIS FORMULA IS NOT A GUARD");
			return;
		}
	}
}