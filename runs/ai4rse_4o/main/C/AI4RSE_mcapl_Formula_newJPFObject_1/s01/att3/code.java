public int newJPFObject(MJIEnv env) {
    String className = getClassNameForFormula();
    if (className == null) {
        return 0;
    }

    int ref = env.newObject(className);
    setReferenceFields(env, ref);
    return ref;
}

private String getClassNameForFormula() {
    if (this instanceof FormulaString) return "hera.language.FormulaString";
    if (this instanceof Atom) return "hera.language.Atom";
    if (this instanceof Not) return "hera.language.Not";
    if (this instanceof Or) return "hera.language.Or";
    if (this instanceof And) return "hera.language.And";
    if (this instanceof Impl) return "hera.language.Impl";
    if (this instanceof Affects) return "hera.language.Affects";
    if (this instanceof AffectsPos) return "hera.language.AffectsPos";
    if (this instanceof AffectsNeg) return "hera.language.AffectsNeg";
    if (this instanceof I) return "hera.language.I";
    if (this instanceof hera.language.Goal) return "hera.language.Goal";
    if (this instanceof Means) return "hera.language.Means";
    if (this instanceof Causes) return "hera.language.Causes";
    if (this instanceof PCauses) return "hera.language.PCauses";
    if (this instanceof SCauses) return "hera.language.SCauses";
    if (this instanceof Explains) return "hera.language.Explains";
    if (this instanceof Prevents) return "hera.language.Prevents";
    if (this instanceof Intervention) return "hera.language.Intervention";
    if (this instanceof Exists) return "hera.language.Exists";
    if (this instanceof Forall) return "hera.language.Forall";
    if (this instanceof Gt) return "hera.language.Gt";
    if (this instanceof Geq) return "hera.language.Geq";
    if (this instanceof Must) return "hera.language.Must";
    if (this instanceof May) return "hera.language.May";
    if (this instanceof K) return "hera.language.K";
    if (this instanceof Consequence) return "hera.language.Consequence";
    if (this instanceof TermFormula) return "hera.language.TermFormula";
    return null;
}

private void setReferenceFields(MJIEnv env, int ref) {
    if (this instanceof FormulaString) {
        env.setReferenceField(ref, "s", env.newString(((FormulaString) this).getString()));
    } else if (this instanceof TermFormula) {
        int tref = ((TermFormula) this).getTerm().newJPFObject(env);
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