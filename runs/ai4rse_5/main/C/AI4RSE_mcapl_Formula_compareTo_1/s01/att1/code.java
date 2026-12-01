@Override
public int compareTo(Object other) {
	if (!(other instanceof Formula)) {
		return 1;
	}

	Formula formula = (Formula) other;
	int orderComparison = Integer.compare(ordernum(), formula.ordernum());
	if (orderComparison != 0) {
		return orderComparison;
	}

	if (this instanceof FormulaString) {
		return ((FormulaString) this).getString()
				.compareTo(((FormulaString) formula).getString());
	}

	if (isUnaryFormula()) {
		return f1.compareTo(formula.f1);
	}

	if (isBinaryFormula()) {
		return compareOperands(formula);
	}

	return toString().compareTo(formula.toString());
}

private boolean isUnaryFormula() {
	return this instanceof Atom
			|| this instanceof Not
			|| this instanceof I
			|| this instanceof hera.language.Goal
			|| this instanceof Must
			|| this instanceof May
			|| this instanceof K
			|| this instanceof Consequence;
}

private boolean isBinaryFormula() {
	return this instanceof Or
			|| this instanceof And
			|| this instanceof Impl
			|| this instanceof AffectsPos
			|| this instanceof AffectsNeg
			|| this instanceof Means
			|| this instanceof Causes
			|| this instanceof PCauses
			|| this instanceof SCauses
			|| this instanceof Explains
			|| this instanceof Prevents
			|| this instanceof Intervention
			|| this instanceof Exists
			|| this instanceof Forall
			|| this instanceof Gt
			|| this instanceof Geq;
}

private int compareOperands(Formula other) {
	int firstOperandComparison = f1.compareTo(other.f1);
	return firstOperandComparison != 0
			? firstOperandComparison
			: f2.compareTo(other.f2);
}