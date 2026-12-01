public int newJPFObject(MJIEnv env) {
    String className = getClassName();
    if (className == null) {
        return 0;
    }

    int ref = env.newObject(className);
    setFields(env, ref);
    return ref;
}

private String getClassName() {
    Map<Class<?>, String> classMapping = Map.ofEntries(
        Map.entry(FormulaString.class, "hera.language.FormulaString"),
        Map.entry(Atom.class, "hera.language.Atom"),
        Map.entry(Not.class, "hera.language.Not"),
        Map.entry(Or.class, "hera.language.Or"),
        Map.entry(And.class, "hera.language.And"),
        Map.entry(Impl.class, "hera.language.Impl"),
        Map.entry(Affects.class, "hera.language.Affects"),
        Map.entry(AffectsPos.class, "hera.language.AffectsPos"),
        Map.entry(AffectsNeg.class, "hera.language.AffectsNeg"),
        Map.entry(I.class, "hera.language.I"),
        Map.entry(hera.language.Goal.class, "hera.language.Goal"),
        Map.entry(Means.class, "hera.language.Means"),
        Map.entry(Causes.class, "hera.language.Causes"),
        Map.entry(PCauses.class, "hera.language.PCauses"),
        Map.entry(SCauses.class, "hera.language.SCauses"),
        Map.entry(Explains.class, "hera.language.Explains"),
        Map.entry(Prevents.class, "hera.language.Prevents"),
        Map.entry(Intervention.class, "hera.language.Intervention"),
        Map.entry(Exists.class, "hera.language.Exists"),
        Map.entry(Forall.class, "hera.language.Forall"),
        Map.entry(Gt.class, "hera.language.Gt"),
        Map.entry(Geq.class, "hera.language.Geq"),
        Map.entry(Must.class, "hera.language.Must"),
        Map.entry(May.class, "hera.language.May"),
        Map.entry(K.class, "hera.language.K"),
        Map.entry(Consequence.class, "hera.language.Consequence"),
        Map.entry(TermFormula.class, "hera.language.TermFormula")
    );

    return classMapping.getOrDefault(this.getClass(), null);
}

private void setFields(MJIEnv env, int ref) {
    if (this instanceof FormulaString) {
        env.setReferenceField(ref, "s", env.newString(((FormulaString) this).getString()));
    } else if (this instanceof TermFormula) {
        int tref = ((TermFormula) this).getTerm().newJPFObject(env);
        env.setReferenceField(ref, "t", tref);
    } else {
        setCommonFields(env, ref);
    }
}

private void setCommonFields(MJIEnv env, int ref) {
    if (hasSingleField()) {
        int f1ref = f1.newJPFObject(env);
        env.setReferenceField(ref, "f1", f1ref);
    } else if (hasTwoFields()) {
        int f1ref = f1.newJPFObject(env);
        int f2ref = f2.newJPFObject(env);
        env.setReferenceField(ref, "f1", f1ref);
        env.setReferenceField(ref, "f2", f2ref);
    }
}

private boolean hasSingleField() {
    return this instanceof Atom || this instanceof Not || this instanceof I || this instanceof hera.language.Goal ||
           this instanceof Must || this instanceof May || this instanceof K || this instanceof Consequence;
}

private boolean hasTwoFields() {
    return this instanceof Or || this instanceof And || this instanceof Impl || this instanceof Affects ||
           this instanceof AffectsPos || this instanceof AffectsNeg || this instanceof Means || this instanceof Causes ||
           this instanceof PCauses || this instanceof SCauses || this instanceof Explains || this instanceof Prevents ||
           this instanceof Intervention || this instanceof Exists || this instanceof Forall || this instanceof Gt ||
           this instanceof Geq;
}