private static final String JPF_PACKAGE = "hera.language.";

private static final Set<String> UNARY_FORMULA_TYPES = Set.of(
		"Atom",
		"Not",
		"I",
		"Goal",
		"Must",
		"May",
		"K",
		"Consequence"
);

private static final Set<String> BINARY_FORMULA_TYPES = Set.of(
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
	if (this instanceof FormulaString) {
		return createFormulaStringJPFObject(env);
	}

	if (this instanceof TermFormula) {
		return createTermFormulaJPFObject(env);
	}

	String formulaType = getClass().getSimpleName();
	if (UNARY_FORMULA_TYPES.contains(formulaType)) {
		return createFormulaJPFObject(env, formulaType, false);
	}

	if (BINARY_FORMULA_TYPES.contains(formulaType)) {
		return createFormulaJPFObject(env, formulaType, true);
	}

	return 0;
}

private int createFormulaStringJPFObject(MJIEnv env) {
	int ref = env.newObject(JPF_PACKAGE + "FormulaString");
	int stringRef = env.newString(((FormulaString) this).getString());
	env.setReferenceField(ref, "s", stringRef);
	return ref;
}

private int createTermFormulaJPFObject(MJIEnv env) {
	int ref = env.newObject(JPF_PACKAGE + "TermFormula");
	int termRef = ((TermFormula) this).getTerm().newJPFObject(env);
	env.setReferenceField(ref, "t", termRef);
	return ref;
}

private int createFormulaJPFObject(
		MJIEnv env, String formulaType, boolean hasSecondOperand) {
	int ref = env.newObject(JPF_PACKAGE + formulaType);
	env.setReferenceField(ref, "f1", f1.newJPFObject(env));

	if (hasSecondOperand) {
		env.setReferenceField(ref, "f2", f2.newJPFObject(env));
	}

	return ref;
}