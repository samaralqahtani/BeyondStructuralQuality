private static final String LANGUAGE_PACKAGE = "hera.language.";

private static final Set<String> UNARY_JPF_TYPES = Set.of(
	"Atom",
	"Not",
	"I",
	"Goal",
	"Must",
	"May",
	"K",
	"Consequence"
);

private static final Set<String> BINARY_JPF_TYPES = Set.of(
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
	String type = getClass().getSimpleName();

	if ("FormulaString".equals(type)) {
		return newFormulaStringJPFObject(env);
	}
	if ("TermFormula".equals(type)) {
		return newTermFormulaJPFObject(env);
	}
	if (UNARY_JPF_TYPES.contains(type)) {
		return newUnaryJPFObject(env, type);
	}
	if (BINARY_JPF_TYPES.contains(type)) {
		return newBinaryJPFObject(env, type);
	}
	return 0;
}

private int newFormulaStringJPFObject(MJIEnv env) {
	int ref = env.newObject(LANGUAGE_PACKAGE + "FormulaString");
	int valueRef = env.newString(((FormulaString) this).getString());
	env.setReferenceField(ref, "s", valueRef);
	return ref;
}

private int newTermFormulaJPFObject(MJIEnv env) {
	int ref = env.newObject(LANGUAGE_PACKAGE + "TermFormula");
	int termRef = ((TermFormula) this).getTerm().newJPFObject(env);
	env.setReferenceField(ref, "t", termRef);
	return ref;
}

private int newUnaryJPFObject(MJIEnv env, String type) {
	int ref = env.newObject(LANGUAGE_PACKAGE + type);
	env.setReferenceField(ref, "f1", f1.newJPFObject(env));
	return ref;
}

private int newBinaryJPFObject(MJIEnv env, String type) {
	int ref = newUnaryJPFObject(env, type);
	env.setReferenceField(ref, "f2", f2.newJPFObject(env));
	return ref;
}