public int newJPFObject(MJIEnv env) {
	if (this instanceof FormulaString) {
		return newFormulaStringJPFObject(env);
	}
	if (this instanceof TermFormula) {
		return newTermFormulaJPFObject(env);
	}

	String type = unaryFormulaType();
	if (type != null) {
		return newUnaryJPFObject(env, type);
	}

	type = logicalBinaryFormulaType();
	if (type == null) {
		type = causalBinaryFormulaType();
	}
	if (type == null) {
		type = remainingBinaryFormulaType();
	}

	return type == null ? 0 : newBinaryJPFObject(env, type);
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

private int newUnaryJPFObject(MJIEnv env, String type) {
	int ref = env.newObject("hera.language." + type);
	env.setReferenceField(ref, "f1", f1.newJPFObject(env));
	return ref;
}

private int newBinaryJPFObject(MJIEnv env, String type) {
	int ref = newUnaryJPFObject(env, type);
	env.setReferenceField(ref, "f2", f2.newJPFObject(env));
	return ref;
}

private String unaryFormulaType() {
	if (this instanceof Atom) {
		return "Atom";
	}
	if (this instanceof Not) {
		return "Not";
	}
	if (this instanceof I) {
		return "I";
	}
	if (this instanceof hera.language.Goal) {
		return "Goal";
	}
	if (this instanceof Must) {
		return "Must";
	}
	if (this instanceof May) {
		return "May";
	}
	if (this instanceof K) {
		return "K";
	}
	if (this instanceof Consequence) {
		return "Consequence";
	}
	return null;
}

private String logicalBinaryFormulaType() {
	if (this instanceof Or) {
		return "Or";
	}
	if (this instanceof And) {
		return "And";
	}
	if (this instanceof Impl) {
		return "Impl";
	}
	if (this instanceof Affects) {
		return "Affects";
	}
	if (this instanceof AffectsPos) {
		return "AffectsPos";
	}
	if (this instanceof AffectsNeg) {
		return "AffectsNeg";
	}
	return null;
}

private String causalBinaryFormulaType() {
	if (this instanceof Means) {
		return "Means";
	}
	if (this instanceof Causes) {
		return "Causes";
	}
	if (this instanceof PCauses) {
		return "PCauses";
	}
	if (this instanceof SCauses) {
		return "SCauses";
	}
	if (this instanceof Explains) {
		return "Explains";
	}
	if (this instanceof Prevents) {
		return "Prevents";
	}
	if (this instanceof Intervention) {
		return "Intervention";
	}
	return null;
}

private String remainingBinaryFormulaType() {
	if (this instanceof Exists) {
		return "Exists";
	}
	if (this instanceof Forall) {
		return "Forall";
	}
	if (this instanceof Gt) {
		return "Gt";
	}
	if (this instanceof Geq) {
		return "Geq";
	}
	return null;
}