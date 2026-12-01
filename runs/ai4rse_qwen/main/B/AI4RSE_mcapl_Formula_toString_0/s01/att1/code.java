public String toString() {
    String f1s = formatFormula(f1);
    String f2s = formatFormula(f2);
    
    return toStringBasedOnType(f1s, f2s);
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

private String toStringBasedOnType(String f1s, String f2s) {
    switch (this.getClass().getSimpleName()) {
        case "Atom":
            return "Atom(" + f1s + ")";
        case "Not":
            return "Not(" + f1s + ")";
        case "Or":
            return "Or(" + f1s + ", " + f2s + ")";
        case "And":
            return "And(" + f1s + ", " + f2s + ")";
        case "Impl":
            return "Impl(" + f1s + ", " + f2s + ")";
        case "Affects":
            return "Affects(" + f1s + ", " + f2s + ")";
        case "AffectsPos":
            return "AffectsPos(" + f1s + ", " + f2s + ")";
        case "AffectsNeg":
            return "AffectsNeg(" + f1s + ", " + f2s + ")";
        case "I":
            return "I(" + f1s + ")";
        case "Goal":
            return "Goal(" + f1s + ")";
        case "Means":
            return "Means(" + f1s + ", " + f2s + ")";
        case "Causes":
            return "Causes(" + f1s + ", " + f2s + ")";
        case "PCauses":
            return "PCauses(" + f1s + ", " + f2s + ")";
        case "SCauses":
            return "SCauses(" + f1s + ", " + f2s + ")";
        case "Explains":
            return "Explains(" + f1s + ", " + f2s + ")";
        case "Prevents":
            return "Prevents(" + f1s + ", " + f2s + ")";
        case "Intervention":
            return "Intervention(" + f1s + ", " + f2s + ")";
        case "Exists":
            return "Exists(" + f1s + ", " + f2s + ")";
        case "Forall":
            return "Forall(" + f1s + ", " + f2s + ")";
        case "Gt":
            return "Gt(" + f1s + ", " + f2s + ")";
        case "Geq":
            return "Geq(" + f1s + ", " + f2s + ")";
        case "Must":
            return "Must(" + f1s + ")";
        case "May":
            return "May(" + f1s + ")";
        case "K":
            return "K(" + f1s + ")";
        case "Consequence":
            return "Consequence(" + f1s + ")";
        default:
            return "";
    }
}