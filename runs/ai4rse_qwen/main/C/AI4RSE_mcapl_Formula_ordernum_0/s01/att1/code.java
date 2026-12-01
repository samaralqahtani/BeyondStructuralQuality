private int ordernum() {
    return getOrderNumberForClass(this.getClass());
}

private static int getOrderNumberForClass(Class<?> clazz) {
    if (FormulaString.class.isAssignableFrom(clazz)) {
        return 0;
    } else if (Atom.class.isAssignableFrom(clazz)) {
        return 1;
    } else if (Not.class.isAssignableFrom(clazz)) {
        return 2;
    } else if (Or.class.isAssignableFrom(clazz)) {
        return 3;
    } else if (And.class.isAssignableFrom(clazz)) {
        return 4;
    } else if (Impl.class.isAssignableFrom(clazz)) {
        return 5;
    } else if (Affects.class.isAssignableFrom(clazz)) {
        return 6;
    } else if (AffectsPos.class.isAssignableFrom(clazz)) {
        return 7;
    } else if (AffectsNeg.class.isAssignableFrom(clazz)) {
        return 8;
    } else if (I.class.isAssignableFrom(clazz)) {
        return 9;
    } else if (hera.language.Goal.class.isAssignableFrom(clazz)) {
        return 10;
    } else if (Means.class.isAssignableFrom(clazz)) {
        return 11;
    } else if (Causes.class.isAssignableFrom(clazz)) {
        return 12;
    } else if (PCauses.class.isAssignableFrom(clazz)) {
        return 13;
    } else if (SCauses.class.isAssignableFrom(clazz)) {
        return 14;
    } else if (Explains.class.isAssignableFrom(clazz)) {
        return 15;
    } else if (Prevents.class.isAssignableFrom(clazz)) {
        return 16;
    } else if (Intervention.class.isAssignableFrom(clazz)) {
        return 17;
    } else if (Exists.class.isAssignableFrom(clazz)) {
        return 18;
    } else if (Forall.class.isAssignableFrom(clazz)) {
        return 19;
    } else if (Gt.class.isAssignableFrom(clazz)) {
        return 20;
    } else if (Geq.class.isAssignableFrom(clazz)) {
        return 21;
    } else if (Must.class.isAssignableFrom(clazz)) {
        return 22;
    } else if (May.class.isAssignableFrom(clazz)) {
        return 23;
    } else if (K.class.isAssignableFrom(clazz)) {
        return 24;
    } else if (Consequence.class.isAssignableFrom(clazz)) {
        return 25;
    } else {
        return 26;
    }
}