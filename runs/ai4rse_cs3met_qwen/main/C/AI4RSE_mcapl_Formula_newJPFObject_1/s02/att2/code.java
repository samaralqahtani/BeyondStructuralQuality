public int newJPFObject(MJIEnv env) {
    if (this instanceof FormulaString) {
        int ref = env.newObject("hera.language.FormulaString");
        env.setReferenceField(ref, "s", env.newString(((FormulaString) this).getString()));
        return ref;
    }
    
    if (this instanceof TermFormula) {
        int ref = env.newObject("hera.language.TermFormula");
        int tref = ((TermFormula) this).getTerm().newJPFObject(env);
        env.setReferenceField(ref, "t", tref);
        return ref;
    }
    
    String className = getJPFClassName();
    if (className == null) {
        return 0;
    }
    
    int ref = env.newObject(className);
    
    // All remaining formula types have at least f1
    int f1ref = f1.newJPFObject(env);
    env.setReferenceField(ref, "f1", f1ref);
    
    // Some formula types also have f2
    if (hasTwoOperands()) {
        int f2ref = f2.newJPFObject(env);
        env.setReferenceField(ref, "f2", f2ref);
    }
    
    return ref;
}

private String getJPFClassName() {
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
    return null;
}

private boolean hasTwoOperands() {
    return !(this instanceof Atom) && !(this instanceof Not) && !(this instanceof I) && 
           !(this instanceof hera.language.Goal) && !(this instanceof Must) && 
           !(this instanceof May) && !(this instanceof K) && !(this instanceof Consequence);
}