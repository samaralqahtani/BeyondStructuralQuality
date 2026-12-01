public String toString() {
    String f1s = formatFormula(f1);
    String f2s = formatFormula(f2);

    return getFormattedString(f1s, f2s);
}

private String formatFormula(Object formula) {
    if (formula == null) {
        return "";
    }
    if (formula instanceof FormulaString) {
        return "'" + ((FormulaString) formula).getString() + "'";
    }
    return formula.toString();
}

private String getFormattedString(String f1s, String f2s) {
    Map<Class<?>, String> formatMap = Map.of(
        Atom.class, "Atom(%s)",
        Not.class, "Not(%s)",
        Or.class, "Or(%s, %s)",
        And.class, "And(%s, %s)",
        Impl.class, "Impl(%s, %s)",
        Affects.class, "Affects(%s, %s)",
        AffectsPos.class, "AffectsPos(%s, %s)",
        AffectsNeg.class, "AffectsNeg(%s, %s)",
        I.class, "I(%s)",
        hera.language.Goal.class, "Goal(%s)",
        Means.class, "Means(%s, %s)",
        Causes.class, "Causes(%s, %s)",
        PCauses.class, "PCauses(%s, %s)",
        SCauses.class, "SCauses(%s, %s)",
        Explains.class, "Explains(%s, %s)",
        Prevents.class, "Prevents(%s, %s)",
        Intervention.class, "Intervention(%s, %s)",
        Exists.class, "Exists(%s, %s)",
        Forall.class, "Forall(%s, %s)",
        Gt.class, "Gt(%s, %s)",
        Geq.class, "Geq(%s, %s)",
        Must.class, "Must(%s)",
        May.class, "May(%s)",
        K.class, "K(%s)",
        Consequence.class, "Consequence(%s)"
    );

    for (Map.Entry<Class<?>, String> entry : formatMap.entrySet()) {
        if (entry.getKey().isInstance(this)) {
            String format = entry.getValue();
            return format.contains("%s, %s") ? String.format(format, f1s, f2s) : String.format(format, f1s);
        }
    }

    return "";
}