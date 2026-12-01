public int newJPFObject(MJIEnv env) {
    FormulaHandler handler = FormulaHandler.getHandler(this);
    if (handler == null) {
        return 0;
    }
    
    String className = handler.getClassName();
    int ref = env.newObject(className);
    
    handler.handleFields(env, ref, this);
    
    return ref;
}

private abstract static class FormulaHandler {
    private static final FormulaHandler FORMULA_STRING_HANDLER = new FormulaHandler() {
        @Override
        public String getClassName() {
            return "hera.language.FormulaString";
        }
        
        @Override
        public void handleFields(MJIEnv env, int ref, Formula formula) {
            FormulaString fs = (FormulaString) formula;
            env.setReferenceField(ref, "s", env.newString(fs.getString()));
        }
    };
    
    private static final FormulaHandler TERM_FORMULA_HANDLER = new FormulaHandler() {
        @Override
        public String getClassName() {
            return "hera.language.TermFormula";
        }
        
        @Override
        public void handleFields(MJIEnv env, int ref, Formula formula) {
            TermFormula tf = (TermFormula) formula;
            int tref = tf.getTerm().newJPFObject(env);
            env.setReferenceField(ref, "t", tref);
        }
    };
    
    private static final FormulaHandler UNARY_FORMULA_HANDLER = new FormulaHandler() {
        @Override
        public void handleFields(MJIEnv env, int ref, Formula formula) {
            int f1ref = formula.f1.newJPFObject(env);
            env.setReferenceField(ref, "f1", f1ref);
        }
    };
    
    private static final FormulaHandler BINARY_FORMULA_HANDLER = new FormulaHandler() {
        @Override
        public void handleFields(MJIEnv env, int ref, Formula formula) {
            int f1ref = formula.f1.newJPFObject(env);
            int f2ref = formula.f2.newJPFObject(env);
            env.setReferenceField(ref, "f1", f1ref);
            env.setReferenceField(ref, "f2", f2ref);
        }
    };
    
    public abstract String getClassName();
    
    public void handleFields(MJIEnv env, int ref, Formula formula) {
        // Default implementation does nothing
    }
    
    public static FormulaHandler getHandler(Formula formula) {
        if (formula instanceof FormulaString) {
            return FORMULA_STRING_HANDLER;
        } else if (formula instanceof TermFormula) {
            return TERM_FORMULA_HANDLER;
        } else if (formula instanceof Atom || 
                   formula instanceof Not || 
                   formula instanceof I || 
                   formula instanceof hera.language.Goal || 
                   formula instanceof Must || 
                   formula instanceof May || 
                   formula instanceof K || 
                   formula instanceof Consequence) {
            return UNARY_FORMULA_HANDLER;
        } else if (formula instanceof Or || 
                   formula instanceof And || 
                   formula instanceof Impl || 
                   formula instanceof Affects || 
                   formula instanceof AffectsPos || 
                   formula instanceof AffectsNeg || 
                   formula instanceof Means || 
                   formula instanceof Causes || 
                   formula instanceof PCauses || 
                   formula instanceof SCauses || 
                   formula instanceof Explains || 
                   formula instanceof Prevents || 
                   formula instanceof Intervention || 
                   formula instanceof Exists || 
                   formula instanceof Forall || 
                   formula instanceof Gt || 
                   formula instanceof Geq) {
            return BINARY_FORMULA_HANDLER;
        }
        return null;
    }
}