@Override
public String toString() {
	String firstOperand = formatOperand(f1);
	String secondOperand = formatOperand(f2);

	String result = renderLogicalFormula(firstOperand, secondOperand);
	if (result == null) {
		result = renderCausalFormula(firstOperand, secondOperand);
	}
	if (result == null) {
		result = renderQuantifiedFormula(firstOperand, secondOperand);
	}
	if (result == null) {
		result = renderModalFormula(firstOperand, secondOperand);
	}
	return result == null ? "" : result;
}

private String renderLogicalFormula(String firstOperand, String secondOperand) {
	if (this instanceof Atom) {
		return unary("Atom", firstOperand);
	}
	if (this instanceof Not) {
		return unary("Not", firstOperand);
	}
	if (this instanceof Or) {
		return binary("Or", firstOperand, secondOperand);
	}
	if (this instanceof And) {
		return binary("And", firstOperand, secondOperand);
	}
	if (this instanceof Impl) {
		return binary("Impl", firstOperand, secondOperand);
	}
	if (this instanceof Affects) {
		return binary("Affects", firstOperand, secondOperand);
	}
	return null;
}

private String renderCausalFormula(String firstOperand, String secondOperand) {
	if (this instanceof AffectsPos) {
		return binary("AffectsPos", firstOperand, secondOperand);
	}
	if (this instanceof AffectsNeg) {
		return binary("AffectsNeg", firstOperand, secondOperand);
	}
	if (this instanceof I) {
		return unary("I", firstOperand);
	}
	if (this instanceof hera.language.Goal) {
		return unary("Goal", firstOperand);
	}
	if (this instanceof Means) {
		return binary("Means", firstOperand, secondOperand);
	}
	if (this instanceof Causes) {
		return binary("Causes", firstOperand, secondOperand);
	}
	return null;
}

private String renderQuantifiedFormula(String firstOperand, String secondOperand) {
	if (this instanceof PCauses) {
		return binary("PCauses", firstOperand, secondOperand);
	}
	if (this instanceof SCauses) {
		return binary("SCauses", firstOperand, secondOperand);
	}
	if (this instanceof Explains) {
		return binary("Explains", firstOperand, secondOperand);
	}
	if (this instanceof Prevents) {
		return binary("Prevents", firstOperand, secondOperand);
	}
	if (this instanceof Intervention) {
		return binary("Intervention", firstOperand, secondOperand);
	}
	if (this instanceof Exists) {
		return binary("Exists", firstOperand, secondOperand);
	}
	return null;
}

private String renderModalFormula(String firstOperand, String secondOperand) {
	if (this instanceof Forall) {
		return binary("Forall", firstOperand, secondOperand);
	}
	if (this instanceof Gt) {
		return binary("Gt", firstOperand, secondOperand);
	}
	if (this instanceof Geq) {
		return binary("Geq", firstOperand, secondOperand);
	}
	if (this instanceof Must) {
		return unary("Must", firstOperand);
	}
	if (this instanceof May) {
		return unary("May", firstOperand);
	}
	if (this instanceof K) {
		return unary("K", firstOperand);
	}
	if (this instanceof Consequence) {
		return unary("Consequence", firstOperand);
	}
	return null;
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

private static String unary(String operator, String operand) {
	return operator + "(" + operand + ")";
}

private static String binary(String operator, String firstOperand, String secondOperand) {
	return operator + "(" + firstOperand + ", " + secondOperand + ")";
}