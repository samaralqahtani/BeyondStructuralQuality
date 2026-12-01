public int newJPFObject(MJIEnv env) {
    String className = getJPFClassName();
    if (className == null) {
        return 0;
    }

    int ref = env.newObject(className);
    
    if (this instanceof FormulaString) {
        env.setReferenceField(ref, "s", env.newString(((FormulaString) this).getString()));
        return ref;
    }
    
    if (this instanceof TermFormula) {
        int tref = ((TermFormula) this).getTerm().newJPFObject(env);
        env.setReferenceField(ref, "t", tref);
        return ref;
    }
    
    // Handle formulas with f1 field
    if (hasF1Field()) {
        int f1ref = f1.newJPFObject(env);
        env.setReferenceField(ref, "f1", f1ref);
        
        // Handle formulas with both f1 and f2 fields
        if (hasF2Field()) {
            int f2ref = f2.newJPFObject(env);
            env.setReferenceField(ref, "f2", f2ref);
        }
    }
    
    return ref;
}

private String getJPFClassName() {
    if (this instanceof FormulaString) {
        return "hera.language.FormulaString";
    } else if (this instanceof Atom) {
        return "hera.language.Atom";
    } else if (this instanceof Not) {
        return "hera.language.Not";
    } else if (this instanceof Or) {
        return "hera.language.Or";
    } else if (this instanceof And) {
        return "hera.language.And";
    } else if (this instanceof Impl) {
        return "hera.language.Impl";
    } else if (this instanceof Affects) {
        return "hera.language.Affects";
    } else if (this instanceof AffectsPos) {
        return "hera.language.AffectsPos";
    } else if (this instanceof AffectsNeg) {
        return "hera.language.AffectsNeg";
    } else if (this instanceof I) {
        return "hera.language.I";
    } else if (this instanceof hera.language.Goal) {
        return "hera.language.Goal";
    } else if (this instanceof Means) {
        return "hera.language.Means";
    } else if (this instanceof Causes) {
        return "hera.language.Causes";
    } else if (this instanceof PCauses) {
        return "hera.language.PCauses";
    } else if (this instanceof SCauses) {
        return "hera.language.SCauses";
    } else if (this instanceof Explains) {
        return "hera.language.Explains";
    } else if (this instanceof Prevents) {
        return "hera.language.Prevents";
    } else if (this instanceof Intervention) {
        return "hera.language.Intervention";
    } else if (this instanceof Exists) {
        return "hera.language.Exists";
    } else if (this instanceof Forall) {
        return "hera.language.Forall";
    } else if (this instanceof Gt) {
        return "hera.language.Gt";
    } else if (this instanceof Geq) {
        return "hera.language.Geq";
    } else if (this instanceof Must) {
        return "hera.language.Must";
    } else if (this instanceof May) {
        return "hera.language.May";
    } else if (this instanceof K) {
        return "hera.language.K";
    } else if (this instanceof Consequence) {
        return "hera.language.Consequence";
    } else if (this instanceof TermFormula) {
        return "hera.language.TermFormula";
    }
    return null;
}

private boolean hasF1Field() {
    return !(this instanceof FormulaString || this instanceof TermFormula);
}

private boolean hasF2Field() {
    return (this instanceof Or || this instanceof And || this instanceof Impl ||
            this instanceof Affects || this instanceof AffectsPos || this instanceof AffectsNeg ||
            this instanceof Means || this instanceof Causes || this instanceof PCauses ||
            this instanceof SCauses || this instanceof Explains || this instanceof Prevents ||
            this instanceof Intervention || this instanceof Exists || this instanceof Forall ||
            this instanceof Gt || this instanceof Geq);
}