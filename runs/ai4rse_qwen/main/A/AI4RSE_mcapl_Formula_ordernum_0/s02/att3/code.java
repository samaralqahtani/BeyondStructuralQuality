private int ordernum() {
    return getOrderNumber(this.getClass());
}

private static int getOrderNumber(Class<?> clazz) {
    // Using a switch expression with pattern matching would be ideal here,
    // but falling back to if-else chain for broader compatibility
    
    if (clazz == FormulaString.class) return 0;
    if (clazz == Atom.class) return 1;
    if (clazz == Not.class) return 2;
    if (clazz == Or.class) return 3;
    if (clazz == And.class) return 4;
    if (clazz == Impl.class) return 5;
    if (clazz == Affects.class) return 6;
    if (clazz == AffectsPos.class) return 7;
    if (clazz == AffectsNeg.class) return 8;
    if (clazz == I.class) return 9;
    if (clazz == hera.language.Goal.class) return 10;
    if (clazz == Means.class) return 11;
    if (clazz == Causes.class) return 12;
    if (clazz == PCauses.class) return 13;
    if (clazz == SCauses.class) return 14;
    if (clazz == Explains.class) return 15;
    if (clazz == Prevents.class) return 16;
    if (clazz == Intervention.class) return 17;
    if (clazz == Exists.class) return 18;
    if (clazz == Forall.class) return 19;
    if (clazz == Gt.class) return 20;
    if (clazz == Geq.class) return 21;
    if (clazz == Must.class) return 22;
    if (clazz == May.class) return 23;
    if (clazz == K.class) return 24;
    if (clazz == Consequence.class) return 25;
    
    return 26;
}