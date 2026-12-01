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
    
    FormulaType formulaType = FormulaType.fromInstance(this);
    if (formulaType == null) {
        return 0;
    }
    
    int ref = env.newObject(formulaType.getClassName());
    
    // Set f1 field for all formula types except FormulaString and TermFormula
    int f1ref = f1.newJPFObject(env);
    env.setReferenceField(ref, "f1", f1ref);
    
    // Set f2 field for binary operations
    if (formulaType.isBinary()) {
        int f2ref = f2.newJPFObject(env);
        env.setReferenceField(ref, "f2", f2ref);
    }
    
    return ref;
}

private enum FormulaType {
    ATOM("hera.language.Atom", false),
    NOT("hera.language.Not", false),
    OR("hera.language.Or", true),
    AND("hera.language.And", true),
    IMPL("hera.language.Impl", true),
    AFFECTS("hera.language.Affects", true),
    AFFECTS_POS("hera.language.AffectsPos", true),
    AFFECTS_NEG("hera.language.AffectsNeg", true),
    I("hera.language.I", false),
    GOAL("hera.language.Goal", false),
    MEANS("hera.language.Means", true),
    CAUSES("hera.language.Causes", true),
    P_CAUSES("hera.language.PCauses", true),
    S_CAUSES("hera.language.SCauses", true),
    EXPLAINS("hera.language.Explains", true),
    PREVENTS("hera.language.Prevents", true),
    INTERVENTION("hera.language.Intervention", true),
    EXISTS("hera.language.Exists", true),
    FORALL("hera.language.Forall", true),
    GT("hera.language.Gt", true),
    GEQ("hera.language.Geq", true),
    MUST("hera.language.Must", false),
    MAY("hera.language.May", false),
    K("hera.language.K", false),
    CONSEQUENCE("hera.language.Consequence", false);
    
    private final String className;
    private final boolean binary;
    
    FormulaType(String className, boolean binary) {
        this.className = className;
        this.binary = binary;
    }
    
    public String getClassName() {
        return className;
    }
    
    public boolean isBinary() {
        return binary;
    }
    
    public static FormulaType fromInstance(Formula formula) {
        if (formula instanceof Atom) return ATOM;
        if (formula instanceof Not) return NOT;
        if (formula instanceof Or) return OR;
        if (formula instanceof And) return AND;
        if (formula instanceof Impl) return IMPL;
        if (formula instanceof Affects) return AFFECTS;
        if (formula instanceof AffectsPos) return AFFECTS_POS;
        if (formula instanceof AffectsNeg) return AFFECTS_NEG;
        if (formula instanceof I) return I;
        if (formula instanceof hera.language.Goal) return GOAL;
        if (formula instanceof Means) return MEANS;
        if (formula instanceof Causes) return CAUSES;
        if (formula instanceof PCauses) return P_CAUSES;
        if (formula instanceof SCauses) return S_CAUSES;
        if (formula instanceof Explains) return EXPLAINS;
        if (formula instanceof Prevents) return PREVENTS;
        if (formula instanceof Intervention) return INTERVENTION;
        if (formula instanceof Exists) return EXISTS;
        if (formula instanceof Forall) return FORALL;
        if (formula instanceof Gt) return GT;
        if (formula instanceof Geq) return GEQ;
        if (formula instanceof Must) return MUST;
        if (formula instanceof May) return MAY;
        if (formula instanceof K) return K;
        if (formula instanceof Consequence) return CONSEQUENCE;
        return null;
    }
}