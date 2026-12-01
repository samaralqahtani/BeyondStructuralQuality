private static final Map<Class<? extends Formula>, Integer> ORDER_MAP = createOrderMap();

private static Map<Class<? extends Formula>, Integer> createOrderMap() {
    Map<Class<? extends Formula>, Integer> orderMap = new HashMap<>();
    orderMap.put(FormulaString.class, 0);
    orderMap.put(Atom.class, 1);
    orderMap.put(Not.class, 2);
    orderMap.put(Or.class, 3);
    orderMap.put(And.class, 4);
    orderMap.put(Impl.class, 5);
    orderMap.put(Affects.class, 6);
    orderMap.put(AffectsPos.class, 7);
    orderMap.put(AffectsNeg.class, 8);
    orderMap.put(I.class, 9);
    orderMap.put(hera.language.Goal.class, 10);
    orderMap.put(Means.class, 11);
    orderMap.put(Causes.class, 12);
    orderMap.put(PCauses.class, 13);
    orderMap.put(SCauses.class, 14);
    orderMap.put(Explains.class, 15);
    orderMap.put(Prevents.class, 16);
    orderMap.put(Intervention.class, 17);
    orderMap.put(Exists.class, 18);
    orderMap.put(Forall.class, 19);
    orderMap.put(Gt.class, 20);
    orderMap.put(Geq.class, 21);
    orderMap.put(Must.class, 22);
    orderMap.put(May.class, 23);
    orderMap.put(K.class, 24);
    orderMap.put(Consequence.class, 25);
    return Collections.unmodifiableMap(orderMap);
}

private int ordernum() {
    Integer order = ORDER_MAP.get(this.getClass());
    return (order != null) ? order : 26;
}