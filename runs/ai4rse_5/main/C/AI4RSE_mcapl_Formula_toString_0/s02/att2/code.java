@Override
public String toString() {
	String firstOperand = formatOperand(f1);
	String secondOperand = formatOperand(f2);
	String operator = getClass().getSimpleName();

	if (isUnaryOperator(operator)) {
		return operator + "(" + firstOperand + ")";
	}
	if (isBinaryOperator(operator)) {
		return operator + "(" + firstOperand + ", " + secondOperand + ")";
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

private static boolean isUnaryOperator(String operator) {
	return ("|Atom|Not|I|Goal|Must|May|K|Consequence|")
			.contains("|" + operator + "|");
}

private static boolean isBinaryOperator(String operator) {
	return ("|Or|And|Impl|Affects|AffectsPos|AffectsNeg|Means|Causes|"
			+ "PCauses|SCauses|Explains|Prevents|Intervention|Exists|Forall|"
			+ "Gt|Geq|").contains("|" + operator + "|");
}