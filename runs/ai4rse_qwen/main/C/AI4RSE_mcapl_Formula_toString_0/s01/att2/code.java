public String toString() {
    String f1s = formatFormula(f1);
    String f2s = formatFormula(f2);
    
    return switch (this) {
        case Atom ignored -> "Atom(" + f1s + ")";
        case Not ignored -> "Not(" + f1s + ")";
        case Or ignored -> "Or(" + f1s + ", " + f2s + ")";
        case And ignored -> "And(" + f1s + ", " + f2s + ")";
        case Impl ignored -> "Impl(" + f1s + ", " + f2s + ")";
        case Affects ignored -> "Affects(" + f1s + ", " + f2s + ")";
        case AffectsPos ignored -> "AffectsPos(" + f1s + ", " + f2s + ")";
        case AffectsNeg ignored -> "AffectsNeg(" + f1s + ", " + f2s + ")";
        case I ignored -> "I(" + f1s + ")";
        case hera.language.Goal ignored -> "Goal(" + f1s + ")";
        case Means ignored -> "Means(" + f1s + ", " + f2s + ")";
        case Causes ignored -> "Causes(" + f1s + ", " + f2s + ")";
        case PCauses ignored -> "PCauses(" + f1s + ", " + f2s + ")";
        case SCauses ignored -> "SCauses(" + f1s + ", " + f2s + ")";
        case Explains ignored -> "Explains(" + f1s + ", " + f2s + ")";
        case Prevents ignored -> "Prevents(" + f1s + ", " + f2s + ")";
        case Intervention ignored -> "Intervention(" + f1s + ", " + f2s + ")";
        case Exists ignored -> "Exists(" + f1s + ", " + f2s + ")";
        case Forall ignored -> "Forall(" + f1s + ", " + f2s + ")";
        case Gt ignored -> "Gt(" + f1s + ", " + f2s + ")";
        case Geq ignored -> "Geq(" + f1s + ", " + f2s + ")";
        case Must ignored -> "Must(" + f1s + ")";
        case May ignored -> "May(" + f1s + ")";
        case K ignored -> "K(" + f1s + ")";
        case Consequence ignored -> "Consequence(" + f1s + ")";
        default -> "";
    };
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