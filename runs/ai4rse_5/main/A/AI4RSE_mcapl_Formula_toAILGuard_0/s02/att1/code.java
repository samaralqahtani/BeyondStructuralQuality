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
	Guard left = toAILGuard(f1);
	Guard right = toAILGuard(f2);

	if (this instanceof FormulaString) {
		return beliefGuard((FormulaString) this);
	}
	if (this instanceof Atom) {
		return left;
	}
	if (this instanceof Not) {
		return new Guard(Guard.GLogicalOp.not, left);
	}
	if (this instanceof Or) {
		return binaryGuard(left, Guard.GLogicalOp.or, right);
	}
	if (this instanceof And) {
		return binaryGuard(left, Guard.GLogicalOp.and, right);
	}
	if (this instanceof Impl) {
		Guard negatedLeft = new Guard(Guard.GLogicalOp.not, left);
		return binaryGuard(negatedLeft, Guard.GLogicalOp.or, right);
	}

	reportUnsupportedGuard();
	return null;
}

private Guard toAILGuard(Formula formula) {
	if (formula == null) {
		return null;
	}
	if (formula instanceof FormulaString) {
		return beliefGuard((FormulaString) formula);
	}
	return formula.toAILGuard();
}

private Guard beliefGuard(FormulaString formula) {
	return new Guard(new GBelief(new Predicate(formula.getString())));
}

private Guard binaryGuard(
		Guard left,
		Guard.GLogicalOp operator,
		Guard right) {
	return new Guard(left, operator, right);
}

private void reportUnsupportedGuard() {
	for (Class<?> unsupportedType : UNSUPPORTED_GUARD_TYPES) {
		if (unsupportedType.isInstance(this)) {
			System.err.println("THIS FORMULA IS NOT A GUARD");
		}
	}
}