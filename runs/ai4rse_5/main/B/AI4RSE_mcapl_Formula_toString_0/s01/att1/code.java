private static final Set<String> UNARY_OPERATORS = Set.of(
		"Atom",
		"Not",
		"I",
		"Goal",
		"Must",
		"May",
		"K",
		"Consequence"
);

private static final Set<String> BINARY_OPERATORS = Set.of(
		"Or",
		"And",
		"Impl",
		"Affects",
		"AffectsPos",
		"AffectsNeg",
		"Means",
		"Causes",
		"PCauses",
		"SCauses",
		"Explains",
		"Prevents",
		"Intervention",
		"Exists",
		"Forall",
		"Gt",
		"Geq"
);

@Override
public String toString() {
	String operator = findOperatorName();

	if (UNARY_OPERATORS.contains(operator)) {
		return operator + "(" + formatOperand(f1) + ")";
	}

	if (BINARY_OPERATORS.contains(operator)) {
		return operator + "(" + formatOperand(f1) + ", " + formatOperand(f2) + ")";
	}

	return "";
}

private String findOperatorName() {
	Class<?> type = getClass();

	while (type != null && Formula.class.isAssignableFrom(type)) {
		String name = type.getSimpleName();
		if (UNARY_OPERATORS.contains(name) || BINARY_OPERATORS.contains(name)) {
			return name;
		}
		type = type.getSuperclass();
	}

	return "";
}

private static String formatOperand(Formula operand) {
	if (operand == null) {
		return "";
	}

	if (operand instanceof FormulaString) {
		return "'" + ((FormulaString) operand).getString() + "'";
	}

	return operand.toString();
}