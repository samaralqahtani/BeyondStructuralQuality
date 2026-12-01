public int newJPFObject(MJIEnv env) {
    String className = getClassNameForFormula(this);
    if (className == null) {
        return 0;
    }

    int ref = env.newObject(className);
    setReferenceFields(env, ref, this);
    return ref;
}

private String getClassNameForFormula(Formula formula) {
    if (formula instanceof FormulaString) return "hera.language.FormulaString";
    if (formula instanceof Atom) return "hera.language.Atom";
    if (formula instanceof Not) return "hera.language.Not";
    if (formula instanceof Or) return "hera.language.Or";
    if (formula instanceof And) return "hera.language.And";
    if (formula instanceof Impl) return "hera.language.Impl";
    if (formula instanceof Affects) return "hera.language.Affects";
    if (formula instanceof AffectsPos) return "hera.language.AffectsPos";
    if (formula instanceof AffectsNeg) return "hera.language.AffectsNeg";
    if (formula instanceof I) return "hera.language.I";
    if (formula instanceof hera.language.Goal) return "hera.language.Goal";
    if (formula instanceof Means) return "hera.language.Means";
    if (formula instanceof Causes) return "hera.language.Causes";
    if (formula instanceof PCauses) return "hera.language.PCauses";
    if (formula instanceof SCauses) return "hera.language.SCauses";
    if (formula instanceof Explains) return "hera.language.Explains";
    if (formula instanceof Prevents) return "hera.language.Prevents";
    if (formula instanceof Intervention) return "hera.language.Intervention";
    if (formula instanceof Exists) return "hera.language.Exists";
    if (formula instanceof Forall) return "hera.language.Forall";
    if (formula instanceof Gt) return "hera.language.Gt";
    if (formula instanceof Geq) return "hera.language.Geq";
    if (formula instanceof Must) return "hera.language.Must";
    if (formula instanceof May) return "hera.language.May";
    if (formula instanceof K) return "hera.language.K";
    if (formula instanceof Consequence) return "hera.language.Consequence";
    if (formula instanceof TermFormula) return "hera.language.TermFormula";
    return null;
}

private void setReferenceFields(MJIEnv env, int ref, Formula formula) {
    if (formula instanceof FormulaString) {
        env.setReferenceField(ref, "s", env.newString(((FormulaString) formula).getString()));
    } else if (formula instanceof TermFormula) {
        int tref = ((TermFormula) formula).getTerm().newJPFObject(env);
        env.setReferenceField(ref, "t", tref);
    } else {
        if (formula.f1 != null) {
            int f1ref = formula.f1.newJPFObject(env);
            env.setReferenceField(ref, "f1", f1ref);
        }
        if (formula.f2 != null) {
            int f2ref = formula.f2.newJPFObject(env);
            env.setReferenceField(ref, "f2", f2ref);
        }
    }
}