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
    if (this instanceof Atom) {
        return "Atom(" + f1s + ")";
    }
    
    if (this instanceof Not) {
        return "Not(" + f1s + ")";
    }
    
    if (this instanceof Or) {
        return "Or(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof And) {
        return "And(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof Impl) {
        return "Impl(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof Affects) {
        return "Affects(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof AffectsPos) {
        return "AffectsPos(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof AffectsNeg) {
        return "AffectsNeg(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof I) {
        return "I(" + f1s + ")";
    }
    
    if (this instanceof hera.language.Goal) {
        return "Goal(" + f1s + ")";
    }
    
    if (this instanceof Means) {
        return "Means(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof Causes) {
        return "Causes(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof PCauses) {
        return "PCauses(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof SCauses) {
        return "SCauses(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof Explains) {
        return "Explains(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof Prevents) {
        return "Prevents(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof Intervention) {
        return "Intervention(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof Exists) {
        return "Exists(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof Forall) {
        return "Forall(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof Gt) {
        return "Gt(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof Geq) {
        return "Geq(" + f1s + ", " + f2s + ")";
    }
    
    if (this instanceof Must) {
        return "Must(" + f1s + ")";
    }
    
    if (this instanceof May) {
        return "May(" + f1s + ")";
    }
    
    if (this instanceof K) {
        return "K(" + f1s + ")";
    }
    
    if (this instanceof Consequence) {
        return "Consequence(" + f1s + ")";
    }
    
    return "";
}