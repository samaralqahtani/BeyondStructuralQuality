public String toString() {
    String f1s = formatFormula(f1);
    String f2s = formatFormula(f2);
    
    return toStringInternal(f1s, f2s);
}

private String toStringInternal(String f1s, String f2s) {
    switch (getFormulaType()) {
        case ATOM: return "Atom(" + f1s + ")";
        case NOT: return "Not(" + f1s + ")";
        case OR: return "Or(" + f1s + ", " + f2s + ")";
        case AND: return "And(" + f1s + ", " + f2s + ")";
        case IMPL: return "Impl(" + f1s + ", " + f2s + ")";
        case AFFECTS: return "Affects(" + f1s + ", " + f2s + ")";
        case AFFECTS_POS: return "AffectsPos(" + f1s + ", " + f2s + ")";
        case AFFECTS_NEG: return "AffectsNeg(" + f1s + ", " + f2s + ")";
        case I: return "I(" + f1s + ")";
        case GOAL: return "Goal(" + f1s + ")";
        case MEANS: return "Means(" + f1s + ", " + f2s + ")";
        case CAUSES: return "Causes(" + f1s + ", " + f2s + ")";
        case P_CAUSES: return "PCauses(" + f1s + ", " + f2s + ")";
        case S_CAUSES: return "SCauses(" + f1s + ", " + f2s + ")";
        case EXPLAINS: return "Explains(" + f1s + ", " + f2s + ")";
        case PREVENTS: return "Prevents(" + f1s + ", " + f2s + ")";
        case INTERVENTION: return "Intervention(" + f1s + ", " + f2s + ")";
        case EXISTS: return "Exists(" + f1s + ", " + f2s + ")";
        case FORALL: return "Forall(" + f1s + ", " + f2s + ")";
        case GT: return "Gt(" + f1s + ", " + f2s + ")";
        case GEQ: return "Geq(" + f1s + ", " + f2s + ")";
        case MUST: return "Must(" + f1s + ")";
        case MAY: return "May(" + f1s + ")";
        case K: return "K(" + f1s + ")";
        case CONSEQUENCE: return "Consequence(" + f1s + ")";
        default: return "";
    }
}

private FormulaType getFormulaType() {
    if (this instanceof Atom) return FormulaType.ATOM;
    if (this instanceof Not) return FormulaType.NOT;
    if (this instanceof Or) return FormulaType.OR;
    if (this instanceof And) return FormulaType.AND;
    if (this instanceof Impl) return FormulaType.IMPL;
    if (this instanceof Affects) return FormulaType.AFFECTS;
    if (this instanceof AffectsPos) return FormulaType.AFFECTS_POS;
    if (this instanceof AffectsNeg) return FormulaType.AFFECTS_NEG;
    if (this instanceof I) return FormulaType.I;
    if (this instanceof hera.language.Goal) return FormulaType.GOAL;
    if (this instanceof Means) return FormulaType.MEANS;
    if (this instanceof Causes) return FormulaType.CAUSES;
    if (this instanceof PCauses) return FormulaType.P_CAUSES;
    if (this instanceof SCauses) return FormulaType.S_CAUSES;
    if (this instanceof Explains) return FormulaType.EXPLAINS;
    if (this instanceof Prevents) return FormulaType.PREVENTS;
    if (this instanceof Intervention) return FormulaType.INTERVENTION;
    if (this instanceof Exists) return FormulaType.EXISTS;
    if (this instanceof Forall) return FormulaType.FORALL;
    if (this instanceof Gt) return FormulaType.GT;
    if (this instanceof Geq) return FormulaType.GEQ;
    if (this instanceof Must) return FormulaType.MUST;
    if (this instanceof May) return FormulaType.MAY;
    if (this instanceof K) return FormulaType.K;
    if (this instanceof Consequence) return FormulaType.CONSEQUENCE;
    return FormulaType.UNKNOWN;
}

private enum FormulaType {
    ATOM, NOT, OR, AND, IMPL, AFFECTS, AFFECTS_POS, AFFECTS_NEG, I, GOAL, 
    MEANS, CAUSES, P_CAUSES, S_CAUSES, EXPLAINS, PREVENTS, INTERVENTION, 
    EXISTS, FORALL, GT, GEQ, MUST, MAY, K, CONSEQUENCE, UNKNOWN
}

private String formatFormula(Formula formula) {
    if (formula == null) {
        return "";
    }
    
    if (formula instanceof FormulaString) {
        return "'" + ((FormulaString) formula).getString() + "'";
    }
    
    return formula.toString();
}