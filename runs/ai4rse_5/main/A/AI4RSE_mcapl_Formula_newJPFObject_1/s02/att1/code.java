private static final String UNARY_TYPES =
		"|hera.language.Atom"
		+ "|hera.language.Not"
		+ "|hera.language.I"
		+ "|hera.language.Goal"
		+ "|hera.language.Must"
		+ "|hera.language.May"
		+ "|hera.language.K"
		+ "|hera.language.Consequence|";

private static final String BINARY_TYPES =
		"|hera.language.Or"
		+ "|hera.language.And"
		+ "|hera.language.Impl"
		+ "|hera.language.Affects"
		+ "|hera.language.AffectsPos"
		+ "|hera.language.AffectsNeg"
		+ "|hera.language.Means"
		+ "|hera.language.Causes"
		+ "|hera.language.PCauses"
		+ "|hera.language.SCauses"
		+ "|hera.language.Explains"
		+ "|hera.language.Prevents"
		+ "|hera.language.Intervention"
		+ "|hera.language.Exists"
		+ "|hera.language.Forall"
		+ "|hera.language.Gt"
		+ "|hera.language.Geq|";

public int newJPFObject(MJIEnv env) {
	if (this instanceof FormulaString) {
		return newFormulaStringJPFObject(env);
	}

	if (this instanceof TermFormula) {
		return newTermFormulaJPFObject(env);
	}

	String type = findSupportedType();
	if (type == null) {
		return 0;
	}

	int ref = env.newObject(type);
	setFormulaField(env, ref, "f1", f1);

	if (isType(BINARY_TYPES, type)) {
		setFormulaField(env, ref, "f2", f2);
	}

	return ref;
}

private int newFormulaStringJPFObject(MJIEnv env) {
	int ref = env.newObject("hera.language.FormulaString");
	int stringRef = env.newString(((FormulaString) this).getString());
	env.setReferenceField(ref, "s", stringRef);
	return ref;
}

private int newTermFormulaJPFObject(MJIEnv env) {
	int ref = env.newObject("hera.language.TermFormula");
	int termRef = ((TermFormula) this).getTerm().newJPFObject(env);
	env.setReferenceField(ref, "t", termRef);
	return ref;
}

private void setFormulaField(MJIEnv env, int ref, String fieldName, Formula formula) {
	env.setReferenceField(ref, fieldName, formula.newJPFObject(env));
}

private String findSupportedType() {
	for (Class<?> type = getClass(); type != null; type = type.getSuperclass()) {
		String typeName = type.getName();
		if (isType(UNARY_TYPES, typeName) || isType(BINARY_TYPES, typeName)) {
			return typeName;
		}
	}
	return null;
}

private static boolean isType(String supportedTypes, String typeName) {
	return supportedTypes.contains("|" + typeName + "|");
}