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
    if (this instanceof I) return formatSingleArg("I", f1s);
    if (this instanceof hera.language.Goal) return formatSingleArg("Goal", f1s);
    if (this instanceof Must) return formatSingleArg("Must", f1s);
    if (this instanceof May) return formatSingleArg("May", f1s);
    if (this instanceof K) return formatSingleArg("K", f1s);
    if (this instanceof Consequence) return formatSingleArg("Consequence", f1s);

    if (this instanceof Or) return formatTwoArgs("Or", f1s, f2s);
    if (this instanceof And) return formatTwoArgs("And", f1s, f2s);
    if (this instanceof Impl) return formatTwoArgs("Impl", f1s, f2s);
    if (this instanceof Affects) return formatTwoArgs("Affects", f1s, f2s);
    if (this instanceof AffectsPos) return formatTwoArgs("AffectsPos", f1s, f2s);
    if (this instanceof AffectsNeg) return formatTwoArgs("AffectsNeg", f1s, f2s);
    if (this instanceof Means) return formatTwoArgs("Means", f1s, f2s);
    if (this instanceof Causes) return formatTwoArgs("Causes", f1s, f2s);
    if (this instanceof PCauses) return formatTwoArgs("PCauses", f1s, f2s);
    if (this instanceof SCauses) return formatTwoArgs("SCauses", f1s, f2s);
    if (this instanceof Explains) return formatTwoArgs("Explains", f1s, f2s);
    if (this instanceof Prevents) return formatTwoArgs("Prevents", f1s, f2s);
    if (this instanceof Intervention) return formatTwoArgs("Intervention", f1s, f2s);
    if (this instanceof Exists) return formatTwoArgs("Exists", f1s, f2s);
    if (this instanceof Forall) return formatTwoArgs("Forall", f1s, f2s);
    if (this instanceof Gt) return formatTwoArgs("Gt", f1s, f2s);
    if (this instanceof Geq) return formatTwoArgs("Geq", f1s, f2s);

    return "";
}

private String formatSingleArg(String type, String arg) {
    return type + "(" + arg + ")";
}

private String formatTwoArgs(String type, String arg1, String arg2) {
    return type + "(" + arg1 + ", " + arg2 + ")";
}