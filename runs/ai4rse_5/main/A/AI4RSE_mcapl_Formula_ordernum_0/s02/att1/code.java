private static final List<Class<?>> ORDERED_FORMULA_TYPES = List.of(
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
);

private int ordernum() {
	for (int order = 0; order < ORDERED_FORMULA_TYPES.size(); order++) {
		if (ORDERED_FORMULA_TYPES.get(order).isInstance(this)) {
			return order;
		}
	}
	return ORDERED_FORMULA_TYPES.size();
}