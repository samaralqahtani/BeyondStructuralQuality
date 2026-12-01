private static final Class<?>[] UNARY_FORMULAS = {
		Atom.class,
		Not.class,
		I.class,
		hera.language.Goal.class,
		Must.class,
		May.class,
		K.class,
		Consequence.class
};

private static final Class<?>[] BINARY_FORMULAS = {
		Or.class,
		And.class,
		Impl.class,
		AffectsPos.class,
		AffectsNeg.class,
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
		Geq.class
};

public int compareTo(Object o) {
	if (!(o instanceof Formula)) {
		return 1;
	}

	Formula other = (Formula) o;
	int orderComparison = Integer.compare(ordernum(), other.ordernum());
	if (orderComparison != 0) {
		return orderComparison;
	}

	if (this instanceof FormulaString) {
		return ((FormulaString) this).getString()
				.compareTo(((FormulaString) other).getString());
	}

	if (isInstanceOfAny(UNARY_FORMULAS)) {
		return f1.compareTo(other.f1);
	}

	if (isInstanceOfAny(BINARY_FORMULAS)) {
		int firstComparison = f1.compareTo(other.f1);
		return firstComparison != 0 ? firstComparison : f2.compareTo(other.f2);
	}

	return toString().compareTo(other.toString());
}

private boolean isInstanceOfAny(Class<?>[] formulaTypes) {
	for (Class<?> formulaType : formulaTypes) {
		if (formulaType.isInstance(this)) {
			return true;
		}
	}
	return false;
}