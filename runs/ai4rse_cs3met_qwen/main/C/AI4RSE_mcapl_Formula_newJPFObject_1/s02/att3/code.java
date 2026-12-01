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
    
    if (formulaType.hasFirstOperand()) {
        int f1ref = f1.newJPFObject(env);
        env.setReferenceField(ref, "f1", f1ref);
    }
    
    if (formulaType.hasSecondOperand()) {
        int f2ref = f2.newJPFObject(env);
        env.setReferenceField(ref, "f2", f2ref);
    }
    
    return ref;
}

private enum FormulaType {
    ATOM("hera.language.Atom", true, false),
    NOT("hera.language.Not", true, false),
    OR("hera.language.Or", true, true),
    AND("hera.language.And", true, true),
    IMPL("hera.language.Impl", true, true),
    AFFECTS("hera.language.Affects", true, true),
    AFFECTS_POS("hera.language.AffectsPos", true, true),
    AFFECTS_NEG("hera.language.AffectsNeg", true, true),
    I("hera.language.I", true, false),
    GOAL("hera.language.Goal", true, false),
    MEANS("hera.language.Means", true, true),
    CAUSES("hera.language.Causes", true, true),
    PCAUSES("hera.language.PCauses", true, true),
    SCAUSES("hera.language.SCauses", true, true),
    EXPLAINS("hera.language.Explains", true, true),
    PREVENTS("hera.language.Prevents", true, true),
    INTERVENTION("hera.language.Intervention", true, true),
    EXISTS("hera.language.Exists", true, true),
    FORALL("hera.language.Forall", true, true),
    GT("hera.language.Gt", true, true),
    GEQ("hera.language.Geq", true, true),
    MUST("hera.language.Must", true, false),
    MAY("hera.language.May", true, false),
    K("hera.language.K", true, false),
    CONSEQUENCE("hera.language.Consequence", true, false);
    
    private final String className;
    private final boolean hasFirstOperand;
    private final boolean hasSecondOperand;
    
    FormulaType(String className, boolean hasFirstOperand, boolean hasSecondOperand) {
        this.className = className;
        this.hasFirstOperand = hasFirstOperand;
        this.hasSecondOperand = hasSecondOperand;
    }
    
    public String getClassName() {
        return className;
    }
    
    public boolean hasFirstOperand() {
        return hasFirstOperand;
    }
    
    public boolean hasSecondOperand() {
        return hasSecondOperand;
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
        if (formula instanceof PCauses) return PCAUSES;
        if (formula instanceof SCauses) return SCAUSES;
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