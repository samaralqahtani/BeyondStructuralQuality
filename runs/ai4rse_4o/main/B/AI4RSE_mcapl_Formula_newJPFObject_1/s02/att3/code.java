public int newJPFObject(MJIEnv env) {
    String className = getClassName();
    if (className == null) {
        return 0;
    }

    int ref = env.newObject(className);

    if (this instanceof FormulaString) {
        handleFormulaString(env, ref);
    } else if (this instanceof TermFormula) {
        handleTermFormula(env, ref);
    } else {
        handleGenericFormula(env, ref);
    }

    return ref;
}

private String getClassName() {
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

private void handleFormulaString(MJIEnv env, int ref) {
    env.setReferenceField(ref, "s", env.newString(((FormulaString) this).getString()));
}

private void handleTermFormula(MJIEnv env, int ref) {
    int tref = ((TermFormula) this).getTerm().newJPFObject(env);
    env.setReferenceField(ref, "t", tref);
}

private void handleGenericFormula(MJIEnv env, int ref) {
    if (f1 != null) {
        int f1ref = f1.newJPFObject(env);
        env.setReferenceField(ref, "f1", f1ref);
    }
    if (f2 != null) {
        int f2ref = f2.newJPFObject(env);
        env.setReferenceField(ref, "f2", f2ref);
    }
}