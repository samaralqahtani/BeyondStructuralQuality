@Override
public String toString() {
	String[] operands = new String[2];
	Formula[] formulas = {f1, f2};

	for (int i = 0; i < formulas.length; i++) {
		Formula formula = formulas[i];
		if (formula instanceof FormulaString) {
			operands[i] = "'" + ((FormulaString) formula).getString() + "'";
		} else {
			operands[i] = formula == null ? "" : formula.toString();
		}
	}

	Class<?>[] types = {
		Atom.class,
		Not.class,
		Or.class,
		And.class,
		Impl.class,
		Affects.class,
		AffectsPos.class,
		AffectsNeg.class,
		I.class,
		hera.language.Goal.class,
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
		Geq.class,
		Must.class,
		May.class,
		K.class,
		Consequence.class
	};

	String[] names = {
		"Atom",
		"Not",
		"Or",
		"And",
		"Impl",
		"Affects",
		"AffectsPos",
		"AffectsNeg",
		"I",
		"Goal",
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
		"Geq",
		"Must",
		"May",
		"K",
		"Consequence"
	};

	int[] arities = {
		1, 1, 2, 2, 2,
		2, 2, 2, 1, 1,
		2, 2, 2, 2, 2,
		2, 2, 2, 2, 2,
		2, 1, 1, 1, 1
	};

	for (int i = 0; i < types.length; i++) {
		if (types[i].isInstance(this)) {
			String arguments = arities[i] == 1
				? operands[0]
				: operands[0] + ", " + operands[1];
			return names[i] + "(" + arguments + ")";
		}
	}

	return "";
}