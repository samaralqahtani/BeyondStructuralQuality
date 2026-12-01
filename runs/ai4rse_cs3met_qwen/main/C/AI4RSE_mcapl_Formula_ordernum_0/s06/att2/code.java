private static final Map<Class<?>, Integer> CLASS_ORDER_MAP = new HashMap<>();

static {
    CLASS_ORDER_MAP.put(FormulaString.class, 0);
    CLASS_ORDER_MAP.put(Atom.class, 1);
    CLASS_ORDER_MAP.put(Not.class, 2);
    CLASS_ORDER_MAP.put(Or.class, 3);
    CLASS_ORDER_MAP.put(And.class, 4);
    CLASS_ORDER_MAP.put(Impl.class, 5);
    CLASS_ORDER_MAP.put(Affects.class, 6);
    CLASS_ORDER_MAP.put(AffectsPos.class, 7);
    CLASS_ORDER_MAP.put(AffectsNeg.class, 8);
    CLASS_ORDER_MAP.put(I.class, 9);
    CLASS_ORDER_MAP.put(hera.language.Goal.class, 10);
    CLASS_ORDER_MAP.put(Means.class, 11);
    CLASS_ORDER_MAP.put(Causes.class, 12);
    CLASS_ORDER_MAP.put(PCauses.class, 13);
    CLASS_ORDER_MAP.put(SCauses.class, 14);
    CLASS_ORDER_MAP.put(Explains.class, 15);
    CLASS_ORDER_MAP.put(Prevents.class, 16);
    CLASS_ORDER_MAP.put(Intervention.class, 17);
    CLASS_ORDER_MAP.put(Exists.class, 18);
    CLASS_ORDER_MAP.put(Forall.class, 19);
    CLASS_ORDER_MAP.put(Gt.class, 20);
    CLASS_ORDER_MAP.put(Geq.class, 21);
    CLASS_ORDER_MAP.put(Must.class, 22);
    CLASS_ORDER_MAP.put(May.class, 23);
    CLASS_ORDER_MAP.put(K.class, 24);
    CLASS_ORDER_MAP.put(Consequence.class, 25);
}

private int ordernum() {
    return CLASS_ORDER_MAP.getOrDefault(this.getClass(), 26);
}