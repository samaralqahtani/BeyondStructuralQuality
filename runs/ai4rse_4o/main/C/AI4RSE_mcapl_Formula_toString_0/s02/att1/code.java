public String toString() {
    String f1s = formatFormulaString(f1);
    String f2s = formatFormulaString(f2);

    return switch (this.getClass().getSimpleName()) {
        case "Atom" -> "Atom(" + f1s + ")";
        case "Not" -> "Not(" + f1s + ")";
        case "Or" -> "Or(" + f1s + ", " + f2s + ")";
        case "And" -> "And(" + f1s + ", " + f2s + ")";
        case "Impl" -> "Impl(" + f1s + ", " + f2s + ")";
        case "Affects" -> "Affects(" + f1s + ", " + f2s + ")";
        case "AffectsPos" -> "AffectsPos(" + f1s + ", " + f2s + ")";
        case "AffectsNeg" -> "AffectsNeg(" + f1s + ", " + f2s + ")";
        case "I" -> "I(" + f1s + ")";
        case "Goal" -> "Goal(" + f1s + ")";
        case "Means" -> "Means(" + f1s + ", " + f2s + ")";
        case "Causes" -> "Causes(" + f1s + ", " + f2s + ")";
        case "PCauses" -> "PCauses(" + f1s + ", " + f2s + ")";
        case "SCauses" -> "SCauses(" + f1s + ", " + f2s + ")";
        case "Explains" -> "Explains(" + f1s + ", " + f2s + ")";
        case "Prevents" -> "Prevents(" + f1s + ", " + f2s + ")";
        case "Intervention" -> "Intervention(" + f1s + ", " + f2s + ")";
        case "Exists" -> "Exists(" + f1s + ", " + f2s + ")";
        case "Forall" -> "Forall(" + f1s + ", " + f2s + ")";
        case "Gt" -> "Gt(" + f1s + ", " + f2s + ")";
        case "Geq" -> "Geq(" + f1s + ", " + f2s + ")";
        case "Must" -> "Must(" + f1s + ")";
        case "May" -> "May(" + f1s + ")";
        case "K" -> "K(" + f1s + ")";
        case "Consequence" -> "Consequence(" + f1s + ")";
        default -> "";
    };
}

private String formatFormulaString(Formula formula) {
    if (formula == null) {
        return "";
    }
    if (formula instanceof FormulaString) {
        return "'" + ((FormulaString) formula).getString() + "'";
    }
    return formula.toString();
}