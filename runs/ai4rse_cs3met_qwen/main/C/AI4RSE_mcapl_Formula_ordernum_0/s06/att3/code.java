private static final Map<Class<?>, Integer> CLASS_ORDER_MAP = Map.ofEntries(
    Map.entry(FormulaString.class, 0),
    Map.entry(Atom.class, 1),
    Map.entry(Not.class, 2),
    Map.entry(Or.class, 3),
    Map.entry(And.class, 4),
    Map.entry(Impl.class, 5),
    Map.entry(Affects.class, 6),
    Map.entry(AffectsPos.class, 7),
    Map.entry(AffectsNeg.class, 8),
    Map.entry(I.class, 9),
    Map.entry(hera.language.Goal.class, 10),
    Map.entry(Means.class, 11),
    Map.entry(Causes.class, 12),
    Map.entry(PCauses.class, 13),
    Map.entry(SCauses.class, 14),
    Map.entry(Explains.class, 15),
    Map.entry(Prevents.class, 16),
    Map.entry(Intervention.class, 17),
    Map.entry(Exists.class, 18),
    Map.entry(Forall.class, 19),
    Map.entry(Gt.class, 20),
    Map.entry(Geq.class, 21),
    Map.entry(Must.class, 22),
    Map.entry(May.class, 23),
    Map.entry(K.class, 24),
    Map.entry(Consequence.class, 25)
);

private int ordernum() {
    return CLASS_ORDER_MAP.getOrDefault(this.getClass(), 26);
}