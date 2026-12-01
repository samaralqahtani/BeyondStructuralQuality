private static final Set<String> UNARY_FORMULAS = Set.of(
		"Atom", "Not", "I", "Goal", "Must", "May", "K", "Consequence"
);

private static final Set<String> BINARY_FORMULAS = Set.of(
		"Or", "And", "Impl", "Affects", "AffectsPos", "AffectsNeg",
		"Means", "Causes", "PCauses", "SCauses", "Explains", "Prevents",
		"Intervention", "Exists", "Forall", "Gt", "Geq"
);

public int newJPFObject(MJIEnv env) {
	String formulaType = getClass().getSimpleName();

	if ("FormulaString".equals(formulaType)) {
		return createFormulaStringObject(env);
	}
	if ("TermFormula".equals(formulaType)) {
		return createTermFormulaObject(env);
	}
	if (UNARY_FORMULAS.contains(formulaType)) {
		return createFormulaObject(env, formulaType, false);
	}
	if (BINARY_FORMULAS.contains(formulaType)) {
		return createFormulaObject(env, formulaType, true);
	}
	return 0;
}

private int createFormulaStringObject(MJIEnv env) {
	int ref = env.newObject("hera.language.FormulaString");
	int stringRef = env.newString(((FormulaString) this).getString());
	env.setReferenceField(ref, "s", stringRef);
	return ref;
}

private int createTermFormulaObject(MJIEnv env) {
	int ref = env.newObject("hera.language.TermFormula");
	int termRef = ((TermFormula) this).getTerm().newJPFObject(env);
	env.setReferenceField(ref, "t", termRef);
	return ref;
}

private int createFormulaObject(MJIEnv env, String formulaType, boolean binary) {
	int ref = env.newObject("hera.language." + formulaType);
	env.setReferenceField(ref, "f1", f1.newJPFObject(env));

	if (binary) {
		env.setReferenceField(ref, "f2", f2.newJPFObject(env));
	}
	return ref;
}