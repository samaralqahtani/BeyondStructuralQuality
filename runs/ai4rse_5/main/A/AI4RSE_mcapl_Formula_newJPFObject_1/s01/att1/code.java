private static final java.util.Set<String> UNARY_JPF_TYPES = jpfTypes(
		"Atom",
		"Not",
		"I",
		"Goal",
		"Must",
		"May",
		"K",
		"Consequence"
);

private static final java.util.Set<String> BINARY_JPF_TYPES = jpfTypes(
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

private static java.util.Set<String> jpfTypes(String... simpleNames) {
	java.util.Set<String> types = new java.util.HashSet<String>();
	for (String simpleName : simpleNames) {
		types.add("hera.language." + simpleName);
	}
	return java.util.Collections.unmodifiableSet(types);
}

public int newJPFObject(MJIEnv env) {
	String className = getClass().getName();

	if ("hera.language.FormulaString".equals(className)) {
		return newJPFFormulaString(env);
	}
	if ("hera.language.TermFormula".equals(className)) {
		return newJPFTermFormula(env);
	}
	if (UNARY_JPF_TYPES.contains(className)) {
		return newJPFUnaryFormula(env, className);
	}
	if (BINARY_JPF_TYPES.contains(className)) {
		return newJPFBinaryFormula(env, className);
	}

	return 0;
}

private int newJPFFormulaString(MJIEnv env) {
	int ref = env.newObject("hera.language.FormulaString");
	int stringRef = env.newString(((FormulaString) this).getString());
	env.setReferenceField(ref, "s", stringRef);
	return ref;
}

private int newJPFTermFormula(MJIEnv env) {
	int ref = env.newObject("hera.language.TermFormula");
	int termRef = ((TermFormula) this).getTerm().newJPFObject(env);
	env.setReferenceField(ref, "t", termRef);
	return ref;
}

private int newJPFUnaryFormula(MJIEnv env, String className) {
	int ref = env.newObject(className);
	env.setReferenceField(ref, "f1", f1.newJPFObject(env));
	return ref;
}

private int newJPFBinaryFormula(MJIEnv env, String className) {
	int ref = newJPFUnaryFormula(env, className);
	env.setReferenceField(ref, "f2", f2.newJPFObject(env));
	return ref;
}