private static final OperatorFormat[] OPERATOR_FORMATS = {
	new OperatorFormat(Atom.class, "Atom", 1),
	new OperatorFormat(Not.class, "Not", 1),
	new OperatorFormat(Or.class, "Or", 2),
	new OperatorFormat(And.class, "And", 2),
	new OperatorFormat(Impl.class, "Impl", 2),
	new OperatorFormat(Affects.class, "Affects", 2),
	new OperatorFormat(AffectsPos.class, "AffectsPos", 2),
	new OperatorFormat(AffectsNeg.class, "AffectsNeg", 2),
	new OperatorFormat(I.class, "I", 1),
	new OperatorFormat(hera.language.Goal.class, "Goal", 1),
	new OperatorFormat(Means.class, "Means", 2),
	new OperatorFormat(Causes.class, "Causes", 2),
	new OperatorFormat(PCauses.class, "PCauses", 2),
	new OperatorFormat(SCauses.class, "SCauses", 2),
	new OperatorFormat(Explains.class, "Explains", 2),
	new OperatorFormat(Prevents.class, "Prevents", 2),
	new OperatorFormat(Intervention.class, "Intervention", 2),
	new OperatorFormat(Exists.class, "Exists", 2),
	new OperatorFormat(Forall.class, "Forall", 2),
	new OperatorFormat(Gt.class, "Gt", 2),
	new OperatorFormat(Geq.class, "Geq", 2),
	new OperatorFormat(Must.class, "Must", 1),
	new OperatorFormat(May.class, "May", 1),
	new OperatorFormat(K.class, "K", 1),
	new OperatorFormat(Consequence.class, "Consequence", 1)
};

@Override
public String toString() {
	for (OperatorFormat format : OPERATOR_FORMATS) {
		if (format.supports(this)) {
			return format.format(f1, f2);
		}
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

private static final class OperatorFormat {
	private final Class<? extends Formula> type;
	private final String name;
	private final int arity;

	private OperatorFormat(
			Class<? extends Formula> type,
			String name,
			int arity) {
		this.type = type;
		this.name = name;
		this.arity = arity;
	}

	private boolean supports(Formula formula) {
		return type.isInstance(formula);
	}

	private String format(Formula first, Formula second) {
		String firstOperand = formatOperand(first);
		if (arity == 1) {
			return name + "(" + firstOperand + ")";
		}
		return name + "(" + firstOperand + ", " + formatOperand(second) + ")";
	}
}