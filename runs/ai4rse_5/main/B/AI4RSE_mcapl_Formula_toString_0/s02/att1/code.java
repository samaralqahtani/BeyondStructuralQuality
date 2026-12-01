private static final String UNARY_OPERATORS =
		"|Atom|Not|I|Goal|Must|May|K|Consequence|";

private static final String BINARY_OPERATORS =
		"|Or|And|Impl|Affects|AffectsPos|AffectsNeg|Means|Causes|"
		+ "PCauses|SCauses|Explains|Prevents|Intervention|Exists|Forall|Gt|Geq|";

@Override
public String toString() {
	String operator = getOperatorName();
	if (operator == null) {
		return "";
	}

	String firstOperand = formatOperand(f1);
	if (isOperator(UNARY_OPERATORS, operator)) {
		return operator + "(" + firstOperand + ")";
	}

	return operator + "(" + firstOperand + ", " + formatOperand(f2) + ")";
}

private String getOperatorName() {
	Class<?> type = getClass();

	while (type != null && Formula.class.isAssignableFrom(type)) {
		String name = type.getSimpleName();
		if (isOperator(UNARY_OPERATORS, name) || isOperator(BINARY_OPERATORS, name)) {
			return name;
		}
		type = type.getSuperclass();
	}

	return null;
}

private static boolean isOperator(String operators, String name) {
	return operators.contains("|" + name + "|");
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