private static final JPFType[] JPF_TYPES = {
	new JPFType("hera.language.Atom", false),
	new JPFType("hera.language.Not", false),
	new JPFType("hera.language.Or", true),
	new JPFType("hera.language.And", true),
	new JPFType("hera.language.Impl", true),
	new JPFType("hera.language.Affects", true),
	new JPFType("hera.language.AffectsPos", true),
	new JPFType("hera.language.AffectsNeg", true),
	new JPFType("hera.language.I", false),
	new JPFType("hera.language.Goal", false),
	new JPFType("hera.language.Means", true),
	new JPFType("hera.language.Causes", true),
	new JPFType("hera.language.PCauses", true),
	new JPFType("hera.language.SCauses", true),
	new JPFType("hera.language.Explains", true),
	new JPFType("hera.language.Prevents", true),
	new JPFType("hera.language.Intervention", true),
	new JPFType("hera.language.Exists", true),
	new JPFType("hera.language.Forall", true),
	new JPFType("hera.language.Gt", true),
	new JPFType("hera.language.Geq", true),
	new JPFType("hera.language.Must", false),
	new JPFType("hera.language.May", false),
	new JPFType("hera.language.K", false),
	new JPFType("hera.language.Consequence", false)
};

public int newJPFObject(MJIEnv env) {
	if (this instanceof FormulaString) {
		return createFormulaStringJPFObject(env);
	}

	JPFType type = findJPFType();
	if (type != null) {
		return createFormulaJPFObject(env, type);
	}

	if (this instanceof TermFormula) {
		return createTermFormulaJPFObject(env);
	}

	return 0;
}

private JPFType findJPFType() {
	for (JPFType type : JPF_TYPES) {
		if (type.matches(this)) {
			return type;
		}
	}
	return null;
}

private int createFormulaStringJPFObject(MJIEnv env) {
	int ref = env.newObject("hera.language.FormulaString");
	int stringRef = env.newString(((FormulaString) this).getString());
	env.setReferenceField(ref, "s", stringRef);
	return ref;
}

private int createTermFormulaJPFObject(MJIEnv env) {
	int ref = env.newObject("hera.language.TermFormula");
	int termRef = ((TermFormula) this).getTerm().newJPFObject(env);
	env.setReferenceField(ref, "t", termRef);
	return ref;
}

private int createFormulaJPFObject(MJIEnv env, JPFType type) {
	int ref = env.newObject(type.className);
	env.setReferenceField(ref, "f1", f1.newJPFObject(env));

	if (type.binary) {
		env.setReferenceField(ref, "f2", f2.newJPFObject(env));
	}

	return ref;
}

private static final class JPFType {
	private final String className;
	private final boolean binary;

	private JPFType(String className, boolean binary) {
		this.className = className;
		this.binary = binary;
	}

	private boolean matches(Formula formula) {
		try {
			ClassLoader loader = Formula.class.getClassLoader();
			return Class.forName(className, false, loader).isInstance(formula);
		} catch (ClassNotFoundException exception) {
			throw new IllegalStateException("Unable to load formula type " + className, exception);
		}
	}
}