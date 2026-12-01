private static final Class<?>[] FORMULA_ORDER = {
	FormulaString.class,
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

private int ordernum() {
	for (int order = 0; order < FORMULA_ORDER.length; order++) {
		if (FORMULA_ORDER[order].isInstance(this)) {
			return order;
		}
	}
	return FORMULA_ORDER.length;
}