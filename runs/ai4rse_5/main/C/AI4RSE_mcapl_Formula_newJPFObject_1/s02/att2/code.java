public int newJPFObject(MJIEnv env) {
	if (this instanceof FormulaString) {
		return createFormulaStringJPFObject(env);
	}

	String className = getInitialUnaryClassName();
	if (className != null) {
		return createFormulaJPFObject(env, className, false);
	}

	className = getInitialBinaryClassName();
	if (className != null) {
		return createFormulaJPFObject(env, className, true);
	}

	className = getMiddleUnaryClassName();
	if (className != null) {
		return createFormulaJPFObject(env, className, false);
	}

	className = getCausalBinaryClassName();
	if (className != null) {
		return createFormulaJPFObject(env, className, true);
	}

	className = getQuantifiedBinaryClassName();
	if (className != null) {
		return createFormulaJPFObject(env, className, true);
	}

	className = getFinalUnaryClassName();
	if (className != null) {
		return createFormulaJPFObject(env, className, false);
	}

	if (this instanceof TermFormula) {
		return createTermFormulaJPFObject(env);
	}

	return 0;
}

private String getInitialUnaryClassName() {
	if (this instanceof Atom) {
		return "hera.language.Atom";
	}
	if (this instanceof Not) {
		return "hera.language.Not";
	}
	return null;
}

private String getInitialBinaryClassName() {
	if (this instanceof Or) {
		return "hera.language.Or";
	}
	if (this instanceof And) {
		return "hera.language.And";
	}
	if (this instanceof Impl) {
		return "hera.language.Impl";
	}
	if (this instanceof Affects) {
		return "hera.language.Affects";
	}
	if (this instanceof AffectsPos) {
		return "hera.language.AffectsPos";
	}
	if (this instanceof AffectsNeg) {
		return "hera.language.AffectsNeg";
	}
	return null;
}

private String getMiddleUnaryClassName() {
	if (this instanceof I) {
		return "hera.language.I";
	}
	if (this instanceof hera.language.Goal) {
		return "hera.language.Goal";
	}
	return null;
}

private String getCausalBinaryClassName() {
	if (this instanceof Means) {
		return "hera.language.Means";
	}
	if (this instanceof Causes) {
		return "hera.language.Causes";
	}
	if (this instanceof PCauses) {
		return "hera.language.PCauses";
	}
	if (this instanceof SCauses) {
		return "hera.language.SCauses";
	}
	if (this instanceof Explains) {
		return "hera.language.Explains";
	}
	if (this instanceof Prevents) {
		return "hera.language.Prevents";
	}
	return null;
}

private String getQuantifiedBinaryClassName() {
	if (this instanceof Intervention) {
		return "hera.language.Intervention";
	}
	if (this instanceof Exists) {
		return "hera.language.Exists";
	}
	if (this instanceof Forall) {
		return "hera.language.Forall";
	}
	if (this instanceof Gt) {
		return "hera.language.Gt";
	}
	if (this instanceof Geq) {
		return "hera.language.Geq";
	}
	return null;
}

private String getFinalUnaryClassName() {
	if (this instanceof Must) {
		return "hera.language.Must";
	}
	if (this instanceof May) {
		return "hera.language.May";
	}
	if (this instanceof K) {
		return "hera.language.K";
	}
	if (this instanceof Consequence) {
		return "hera.language.Consequence";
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

private int createFormulaJPFObject(
		MJIEnv env, String className, boolean hasSecondOperand) {
	int ref = env.newObject(className);
	env.setReferenceField(ref, "f1", f1.newJPFObject(env));

	if (hasSecondOperand) {
		env.setReferenceField(ref, "f2", f2.newJPFObject(env));
	}

	return ref;
}