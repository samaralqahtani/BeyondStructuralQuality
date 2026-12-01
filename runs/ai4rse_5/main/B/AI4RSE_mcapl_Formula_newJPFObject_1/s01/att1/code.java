private static final String JPF_PACKAGE = "hera.language.";

private static final Set<String> UNARY_FORMULAS = Set.of(
		"Atom",
		"Not",
		"I",
		"Goal",
		"Must",
		"May",
		"K",
		"Consequence"
);

private static final Set<String> BINARY_FORMULAS = Set.of(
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

public int newJPFObject(MJIEnv env) {
	String formulaType = resolveFormulaType();

	if (formulaType == null) {
		return 0;
	}
	if ("FormulaString".equals(formulaType)) {
		return createFormulaStringObject(env);
	}
	if ("TermFormula".equals(formulaType)) {
		return createTermFormulaObject(env);
	}

	return createOperandFormulaObject(env, formulaType);
}

private String resolveFormulaType() {
	Class<?> type = getClass();

	while (type != null && Formula.class.isAssignableFrom(type)) {
		String simpleName = type.getSimpleName();

		if (isSupportedFormulaType(simpleName)) {
			return simpleName;
		}
		type = type.getSuperclass();
	}

	return null;
}

private boolean isSupportedFormulaType(String type) {
	return "FormulaString".equals(type)
			|| "TermFormula".equals(type)
			|| UNARY_FORMULAS.contains(type)
			|| BINARY_FORMULAS.contains(type);
}

private int createFormulaStringObject(MJIEnv env) {
	int ref = env.newObject(JPF_PACKAGE + "FormulaString");
	int stringRef = env.newString(((FormulaString) this).getString());
	env.setReferenceField(ref, "s", stringRef);
	return ref;
}

private int createTermFormulaObject(MJIEnv env) {
	int ref = env.newObject(JPF_PACKAGE + "TermFormula");
	int termRef = ((TermFormula) this).getTerm().newJPFObject(env);
	env.setReferenceField(ref, "t", termRef);
	return ref;
}

private int createOperandFormulaObject(MJIEnv env, String formulaType) {
	int ref = env.newObject(JPF_PACKAGE + formulaType);
	env.setReferenceField(ref, "f1", f1.newJPFObject(env));

	if (BINARY_FORMULAS.contains(formulaType)) {
		env.setReferenceField(ref, "f2", f2.newJPFObject(env));
	}

	return ref;
}