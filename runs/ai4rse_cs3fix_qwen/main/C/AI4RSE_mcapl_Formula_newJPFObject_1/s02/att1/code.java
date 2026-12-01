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
    
    // Handle unary operators (single child f1)
    if (this instanceof Atom || this instanceof Not || this instanceof I || 
        this instanceof hera.language.Goal || this instanceof Must || 
        this instanceof May || this instanceof K || this instanceof Consequence) {
        String className = getClassName(this);
        int ref = env.newObject(className);
        int f1ref = f1.newJPFObject(env);
        env.setReferenceField(ref, "f1", f1ref);
        return ref;
    }
    
    // Handle binary operators (two children f1 and f2)
    if (this instanceof Or || this instanceof And || this instanceof Impl || 
        this instanceof Affects || this instanceof AffectsPos || this instanceof AffectsNeg ||
        this instanceof Means || this instanceof Causes || this instanceof PCauses ||
        this instanceof SCauses || this instanceof Explains || this instanceof Prevents ||
        this instanceof Intervention || this instanceof Exists || this instanceof Forall ||
        this instanceof Gt || this instanceof Geq) {
        String className = getClassName(this);
        int ref = env.newObject(className);
        int f1ref = f1.newJPFObject(env);
        int f2ref = f2.newJPFObject(env);
        env.setReferenceField(ref, "f1", f1ref);
        env.setReferenceField(ref, "f2", f2ref);
        return ref;
    }
    
    return 0;
}

private String getClassName(Formula formula) {
    String fullName = formula.getClass().getName();
    // Extract the simple class name part after the last dot
    int lastDotIndex = fullName.lastIndexOf('.');
    if (lastDotIndex >= 0 && lastDotIndex < fullName.length() - 1) {
        return "hera.language." + fullName.substring(lastDotIndex + 1);
    }
    return fullName;
}