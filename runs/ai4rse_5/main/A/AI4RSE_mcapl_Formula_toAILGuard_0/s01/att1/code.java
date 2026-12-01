public Guard toAILGuard() {
	if (this instanceof FormulaString) {
		return toBeliefGuard((FormulaString) this);
	}

	if (this instanceof Atom) {
		return toOperandGuard(f1);
	}

	if (this instanceof Not) {
		return new Guard(Guard.GLogicalOp.not, toOperandGuard(f1));
	}

	if (this instanceof Or) {
		return binaryGuard(Guard.GLogicalOp.or);
	}

	if (this instanceof And) {
		return binaryGuard(Guard.GLogicalOp.and);
	}

	if (this instanceof Impl) {
		Guard antecedent = new Guard(Guard.GLogicalOp.not, toOperandGuard(f1));
		return new Guard(antecedent, Guard.GLogicalOp.or, toOperandGuard(f2));
	}

	System.err.println("THIS FORMULA IS NOT A GUARD");
	return null;
}

private Guard binaryGuard(Guard.GLogicalOp operator) {
	return new Guard(toOperandGuard(f1), operator, toOperandGuard(f2));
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