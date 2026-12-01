public Guard toAILGuard() {
	if (this instanceof FormulaString) {
		return toBeliefGuard((FormulaString) this);
	}

	Guard left = toAILGuard(f1);

	if (this instanceof Atom) {
		return left;
	}
	if (this instanceof Not) {
		return new Guard(Guard.GLogicalOp.not, left);
	}

	Guard right = toAILGuard(f2);

	if (this instanceof Or) {
		return new Guard(left, Guard.GLogicalOp.or, right);
	}
	if (this instanceof And) {
		return new Guard(left, Guard.GLogicalOp.and, right);
	}
	if (this instanceof Impl) {
		Guard negatedLeft = new Guard(Guard.GLogicalOp.not, left);
		return new Guard(negatedLeft, Guard.GLogicalOp.or, right);
	}

	System.err.println("THIS FORMULA IS NOT A GUARD");
	return null;
}

private Guard toAILGuard(Formula formula) {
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