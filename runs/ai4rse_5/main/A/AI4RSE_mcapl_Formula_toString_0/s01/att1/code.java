private static final java.util.Set<String> UNARY_OPERATORS =
		java.util.Collections.unmodifiableSet(
				new java.util.HashSet<String>(java.util.Arrays.asList(
						"Atom",
						"Not",
						"I",
						"Goal",
						"Must",
						"May",
						"K",
						"Consequence"
				)));

private static final java.util.Set<String> BINARY_OPERATORS =
		java.util.Collections.unmodifiableSet(
				new java.util.HashSet<String>(java.util.Arrays.asList(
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
				)));

@Override
public String toString() {
	String operator = getClass().getSimpleName();
	String firstOperand = formatOperand(f1);

	if (UNARY_OPERATORS.contains(operator)) {
		return operator + "(" + firstOperand + ")";
	}

	if (BINARY_OPERATORS.contains(operator)) {
		return operator + "(" + firstOperand + ", " + formatOperand(f2) + ")";
	}

	return "";
}

private static String formatOperand(Object operand) {
	if (operand == null) {
		return "";
	}

	if (operand instanceof FormulaString) {
		return "'" + ((FormulaString) operand).getString() + "'";
	}

	return operand.toString();
}