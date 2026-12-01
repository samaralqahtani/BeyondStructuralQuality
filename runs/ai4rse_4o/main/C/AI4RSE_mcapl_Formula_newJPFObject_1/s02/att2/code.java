public int newJPFObject(MJIEnv env) {
    String className = getClassNameForInstance();
    if (className == null) {
        return 0;
    }

    int ref = env.newObject(className);
    setReferenceFields(env, ref);
    return ref;
}

private String getClassNameForInstance() {
    return switch (this.getClass().getSimpleName()) {
        case "FormulaString" -> "hera.language.FormulaString";
        case "Atom" -> "hera.language.Atom";
        case "Not" -> "hera.language.Not";
        case "Or" -> "hera.language.Or";
        case "And" -> "hera.language.And";
        case "Impl" -> "hera.language.Impl";
        case "Affects" -> "hera.language.Affects";
        case "AffectsPos" -> "hera.language.AffectsPos";
        case "AffectsNeg" -> "hera.language.AffectsNeg";
        case "I" -> "hera.language.I";
        case "Goal" -> "hera.language.Goal";
        case "Means" -> "hera.language.Means";
        case "Causes" -> "hera.language.Causes";
        case "PCauses" -> "hera.language.PCauses";
        case "SCauses" -> "hera.language.SCauses";
        case "Explains" -> "hera.language.Explains";
        case "Prevents" -> "hera.language.Prevents";
        case "Intervention" -> "hera.language.Intervention";
        case "Exists" -> "hera.language.Exists";
        case "Forall" -> "hera.language.Forall";
        case "Gt" -> "hera.language.Gt";
        case "Geq" -> "hera.language.Geq";
        case "Must" -> "hera.language.Must";
        case "May" -> "hera.language.May";
        case "K" -> "hera.language.K";
        case "Consequence" -> "hera.language.Consequence";
        case "TermFormula" -> "hera.language.TermFormula";
        default -> null;
    };
}

private void setReferenceFields(MJIEnv env, int ref) {
    if (this instanceof FormulaString) {
        env.setReferenceField(ref, "s", env.newString(((FormulaString) this).getString()));
    } else if (this instanceof TermFormula) {
        int tref = ((TermFormula) this).getTerm().newJPFObject(env);
        env.setReferenceField(ref, "t", tref);
    } else {
        setF1Field(env, ref);
        if (requiresF2Field()) {
            setF2Field(env, ref);
        }
    }
}

private void setF1Field(MJIEnv env, int ref) {
    if (f1 != null) {
        int f1ref = f1.newJPFObject(env);
        env.setReferenceField(ref, "f1", f1ref);
    }
}

private void setF2Field(MJIEnv env, int ref) {
    if (f2 != null) {
        int f2ref = f2.newJPFObject(env);
        env.setReferenceField(ref, "f2", f2ref);
    }
}

private boolean requiresF2Field() {
    return Set.of(
        "Or", "And", "Impl", "Affects", "AffectsPos", "AffectsNeg", "Means", "Causes",
        "PCauses", "SCauses", "Explains", "Prevents", "Intervention", "Exists", "Forall",
        "Gt", "Geq"
    ).contains(this.getClass().getSimpleName());
}