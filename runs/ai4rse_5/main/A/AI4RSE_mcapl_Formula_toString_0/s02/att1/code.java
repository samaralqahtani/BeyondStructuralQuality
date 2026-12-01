private static final OperatorSpec[] OPERATOR_SPECS = {
		new OperatorSpec(Atom.class, 1),
		new OperatorSpec(Not.class, 1),
		new OperatorSpec(Or.class, 2),
		new OperatorSpec(And.class, 2),
		new OperatorSpec(Impl.class, 2),
		new OperatorSpec(Affects.class, 2),
		new OperatorSpec(AffectsPos.class, 2),
		new OperatorSpec(AffectsNeg.class, 2),
		new OperatorSpec(I.class, 1),
		new OperatorSpec(hera.language.Goal.class, 1),
		new OperatorSpec(Means.class, 2),
		new OperatorSpec(Causes.class, 2),
		new OperatorSpec(PCauses.class, 2),
		new OperatorSpec(SCauses.class, 2),
		new OperatorSpec(Explains.class, 2),
		new OperatorSpec(Prevents.class, 2),
		new OperatorSpec(Intervention.class, 2),
		new OperatorSpec(Exists.class, 2),
		new OperatorSpec(Forall.class, 2),
		new OperatorSpec(Gt.class, 2),
		new OperatorSpec(Geq.class, 2),
		new OperatorSpec(Must.class, 1),
		new OperatorSpec(May.class, 1),
		new OperatorSpec(K.class, 1),
		new OperatorSpec(Consequence.class, 1)
};

@Override
public String toString() {
	String first = formatOperand(f1);
	String second = formatOperand(f2);

	for (OperatorSpec operator : OPERATOR_SPECS) {
		if (operator.type.isInstance(this)) {
			return operator.format(first, second);
		}
	}

	return "";
}

private static String formatOperand(Object operand) {
	if (operand instanceof FormulaString) {
		return "'" + ((FormulaString) operand).getString() + "'";
	}
	return operand == null ? "" : operand.toString();
}

private static final class OperatorSpec {
	private final Class<?> type;
	private final int arity;

	private OperatorSpec(Class<?> type, int arity) {
		this.type = type;
		this.arity = arity;
	}

	private String format(String first, String second) {
		String name = type.getSimpleName();
		return arity == 1
				? name + "(" + first + ")"
				: name + "(" + first + ", " + second + ")";
	}
}