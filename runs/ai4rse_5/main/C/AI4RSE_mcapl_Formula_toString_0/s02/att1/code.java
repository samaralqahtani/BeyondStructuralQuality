private static final OperatorSpec[] OPERATORS = {
		new OperatorSpec(Atom.class, "Atom", 1),
		new OperatorSpec(Not.class, "Not", 1),
		new OperatorSpec(Or.class, "Or", 2),
		new OperatorSpec(And.class, "And", 2),
		new OperatorSpec(Impl.class, "Impl", 2),
		new OperatorSpec(Affects.class, "Affects", 2),
		new OperatorSpec(AffectsPos.class, "AffectsPos", 2),
		new OperatorSpec(AffectsNeg.class, "AffectsNeg", 2),
		new OperatorSpec(I.class, "I", 1),
		new OperatorSpec(hera.language.Goal.class, "Goal", 1),
		new OperatorSpec(Means.class, "Means", 2),
		new OperatorSpec(Causes.class, "Causes", 2),
		new OperatorSpec(PCauses.class, "PCauses", 2),
		new OperatorSpec(SCauses.class, "SCauses", 2),
		new OperatorSpec(Explains.class, "Explains", 2),
		new OperatorSpec(Prevents.class, "Prevents", 2),
		new OperatorSpec(Intervention.class, "Intervention", 2),
		new OperatorSpec(Exists.class, "Exists", 2),
		new OperatorSpec(Forall.class, "Forall", 2),
		new OperatorSpec(Gt.class, "Gt", 2),
		new OperatorSpec(Geq.class, "Geq", 2),
		new OperatorSpec(Must.class, "Must", 1),
		new OperatorSpec(May.class, "May", 1),
		new OperatorSpec(K.class, "K", 1),
		new OperatorSpec(Consequence.class, "Consequence", 1)
};

@Override
public String toString() {
	OperatorSpec operator = findOperator();
	if (operator == null) {
		return "";
	}

	String firstOperand = formatOperand(f1);
	if (operator.arity == 1) {
		return operator.name + "(" + firstOperand + ")";
	}

	return operator.name + "(" + firstOperand + ", " + formatOperand(f2) + ")";
}

private OperatorSpec findOperator() {
	for (OperatorSpec operator : OPERATORS) {
		if (operator.type.isInstance(this)) {
			return operator;
		}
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

private static final class OperatorSpec {
	private final Class<? extends Formula> type;
	private final String name;
	private final int arity;

	private OperatorSpec(
			Class<? extends Formula> type,
			String name,
			int arity) {
		this.type = type;
		this.name = name;
		this.arity = arity;
	}
}