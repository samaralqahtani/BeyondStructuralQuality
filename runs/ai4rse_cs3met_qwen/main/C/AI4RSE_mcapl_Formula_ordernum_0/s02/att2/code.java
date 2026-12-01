private int ordernum() {
    return OrdernumCalculator.getOrder(this);
}

private static class OrdernumCalculator {
    private static final java.util.Map<Class<?>, Integer> ORDER_MAP = createOrderMap();

    private static java.util.Map<Class<?>, Integer> createOrderMap() {
        java.util.Map<Class<?>, Integer> map = new java.util.HashMap<>();
        map.put(FormulaString.class, 0);
        map.put(Atom.class, 1);
        map.put(Not.class, 2);
        map.put(Or.class, 3);
        map.put(And.class, 4);
        map.put(Impl.class, 5);
        map.put(Affects.class, 6);
        map.put(AffectsPos.class, 7);
        map.put(AffectsNeg.class, 8);
        map.put(I.class, 9);
        map.put(hera.language.Goal.class, 10);
        map.put(Means.class, 11);
        map.put(Causes.class, 12);
        map.put(PCauses.class, 13);
        map.put(SCauses.class, 14);
        map.put(Explains.class, 15);
        map.put(Prevents.class, 16);
        map.put(Intervention.class, 17);
        map.put(Exists.class, 18);
        map.put(Forall.class, 19);
        map.put(Gt.class, 20);
        map.put(Geq.class, 21);
        map.put(Must.class, 22);
        map.put(May.class, 23);
        map.put(K.class, 24);
        map.put(Consequence.class, 25);
        return java.util.Collections.unmodifiableMap(map);
    }

    public static int getOrder(Object obj) {
        if (obj == null) {
            return 26;
        }
        return ORDER_MAP.getOrDefault(obj.getClass(), 26);
    }
}