public String toString() {
    String f1s = formatFormulaString(f1);
    String f2s = formatFormulaString(f2);

    return getFormattedString(f1s, f2s);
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

private String getFormattedString(String f1s, String f2s) {
    if (this instanceof Atom) return formatSingleArg("Atom", f1s);
    if (this instanceof Not) return formatSingleArg("Not", f1s);
    if (this instanceof Or) return formatDoubleArg("Or", f1s, f2s);
    if (this instanceof And) return formatDoubleArg("And", f1s, f2s);
    if (this instanceof Impl) return formatDoubleArg("Impl", f1s, f2s);
    if (this instanceof Affects) return formatDoubleArg("Affects", f1s, f2s);
    if (this instanceof AffectsPos) return formatDoubleArg("AffectsPos", f1s, f2s);
    if (this instanceof AffectsNeg) return formatDoubleArg("AffectsNeg", f1s, f2s);
    if (this instanceof I) return formatSingleArg("I", f1s);
    if (this instanceof hera.language.Goal) return formatSingleArg("Goal", f1s);
    if (this instanceof Means) return formatDoubleArg("Means", f1s, f2s);
    if (this instanceof Causes) return formatDoubleArg("Causes", f1s, f2s);
    if (this instanceof PCauses) return formatDoubleArg("PCauses", f1s, f2s);
    if (this instanceof SCauses) return formatDoubleArg("SCauses", f1s, f2s);
    if (this instanceof Explains) return formatDoubleArg("Explains", f1s, f2s);
    if (this instanceof Prevents) return formatDoubleArg("Prevents", f1s, f2s);
    if (this instanceof Intervention) return formatDoubleArg("Intervention", f1s, f2s);
    if (this instanceof Exists) return formatDoubleArg("Exists", f1s, f2s);
    if (this instanceof Forall) return formatDoubleArg("Forall", f1s, f2s);
    if (this instanceof Gt) return formatDoubleArg("Gt", f1s, f2s);
    if (this instanceof Geq) return formatDoubleArg("Geq", f1s, f2s);
    if (this instanceof Must) return formatSingleArg("Must", f1s);
    if (this instanceof May) return formatSingleArg("May", f1s);
    if (this instanceof K) return formatSingleArg("K", f1s);
    if (this instanceof Consequence) return formatSingleArg("Consequence", f1s);

    return "";
}

private String formatSingleArg(String type, String arg) {
    return type + "(" + arg + ")";
}

private String formatDoubleArg(String type, String arg1, String arg2) {
    return type + "(" + arg1 + ", " + arg2 + ")";
}