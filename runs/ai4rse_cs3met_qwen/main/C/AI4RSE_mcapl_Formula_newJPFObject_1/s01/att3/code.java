public int newJPFObject(MJIEnv env) {
    if (this instanceof FormulaString) {
        return createFormulaStringObject(env);
    }
    
    if (this instanceof TermFormula) {
        return createTermFormulaObject(env);
    }
    
    String className = getJPFClassName();
    if (className == null) {
        return 0;
    }
    
    int ref = env.newObject(className);
    
    if (hasSingleOperand()) {
        int f1ref = f1.newJPFObject(env);
        env.setReferenceField(ref, "f1", f1ref);
    } else if (hasDoubleOperand()) {
        int f1ref = f1.newJPFObject(env);
        int f2ref = f2.newJPFObject(env);
        env.setReferenceField(ref, "f1", f1ref);
        env.setReferenceField(ref, "f2", f2ref);
    }
    
    return ref;
}

private String getJPFClassName() {
    if (isUnaryOperator() || isBinaryOperator()) {
        return "hera.language." + this.getClass().getSimpleName();
    }
    return null;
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

private boolean hasSingleOperand() {
    return isUnaryOperator();
}

private boolean hasDoubleOperand() {
    return isBinaryOperator();
}

private int createFormulaStringObject(MJIEnv env) {
    int ref = env.newObject("hera.language.FormulaString");
    env.setReferenceField(ref, "s", env.newString(((FormulaString) this).getString()));
    return ref;
}

private int createTermFormulaObject(MJIEnv env) {
    int ref = env.newObject("hera.language.TermFormula");
    int tref = ((TermFormula) this).getTerm().newJPFObject(env);
    env.setReferenceField(ref, "t", tref);
    return ref;
}