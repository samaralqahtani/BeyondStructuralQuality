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
    if (isUnaryOperator()) {
        return createUnaryOperatorObject(env);
    }
    
    // Handle binary operators (children f1 and f2)
    if (isBinaryOperator()) {
        return createBinaryOperatorObject(env);
    }
    
    return 0;
}

private boolean isUnaryOperator() {
    return this instanceof Atom || this instanceof Not || this instanceof I || 
           this instanceof hera.language.Goal || this instanceof Must || 
           this instanceof May || this instanceof K || this instanceof Consequence;
}

private boolean isBinaryOperator() {
    return this instanceof Or || this instanceof And || this instanceof Impl || 
           this instanceof Affects || this instanceof AffectsPos || this instanceof AffectsNeg || 
           this instanceof Means || this instanceof Causes || this instanceof PCauses || 
           this instanceof SCauses || this instanceof Explains || this instanceof Prevents || 
           this instanceof Intervention || this instanceof Exists || this instanceof Forall || 
           this instanceof Gt || this instanceof Geq;
}

private int createUnaryOperatorObject(MJIEnv env) {
    String className = this.getClass().getName();
    int ref = env.newObject(className);
    int f1ref = f1.newJPFObject(env);
    env.setReferenceField(ref, "f1", f1ref);
    return ref;
}

private int createBinaryOperatorObject(MJIEnv env) {
    String className = this.getClass().getName();
    int ref = env.newObject(className);
    int f1ref = f1.newJPFObject(env);
    int f2ref = f2.newJPFObject(env);
    env.setReferenceField(ref, "f1", f1ref);
    env.setReferenceField(ref, "f2", f2ref);
    return ref;
}