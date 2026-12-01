public int newJPFObject(MJIEnv env) {
    String className = getClassNameForFormula(this);
    if (className == null) {
        return 0;
    }

    int ref = env.newObject(className);
    setReferenceFields(env, ref);
    return ref;
}

private String getClassNameForFormula(Formula formula) {
    return switch (formula.getClass().getSimpleName()) {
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
    if (this instanceof FormulaString formulaString) {
        env.setReferenceField(ref, "s", env.newString(formulaString.getString()));
    } else if (this instanceof TermFormula termFormula) {
        int tref = termFormula.getTerm().newJPFObject(env);
        env.setReferenceField(ref, "t", tref);
    } else {
        setFieldIfNotNull(env, ref, "f1", f1);
        setFieldIfNotNull(env, ref, "f2", f2);
    }
}

private void setFieldIfNotNull(MJIEnv env, int ref, String fieldName, Formula formula) {
    if (formula != null) {
        int formulaRef = formula.newJPFObject(env);
        env.setReferenceField(ref, fieldName, formulaRef);
    }
}