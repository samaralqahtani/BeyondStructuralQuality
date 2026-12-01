public int compareTo(Object o) {
    if (!(o instanceof Formula)) {
        return 1;
    }

    Formula otherFormula = (Formula) o;
    int orderComparison = Integer.compare(ordernum(), otherFormula.ordernum());
    if (orderComparison != 0) {
        return orderComparison;
    }

    if (this instanceof FormulaString && otherFormula instanceof FormulaString) {
        return compareFormulaStrings((FormulaString) this, (FormulaString) otherFormula);
    }

    if (isSingleOperandType()) {
        return f1.compareTo(otherFormula.f1);
    }

    if (isDoubleOperandType()) {
        int firstOperandComparison = f1.compareTo(otherFormula.f1);
        return firstOperandComparison != 0 ? firstOperandComparison : f2.compareTo(otherFormula.f2);
    }

    return this.toString().compareTo(otherFormula.toString());
}

private int compareFormulaStrings(FormulaString thisFormula, FormulaString otherFormula) {
    return thisFormula.getString().compareTo(otherFormula.getString());
}

private boolean isSingleOperandType() {
    return this instanceof Atom || this instanceof Not || this instanceof I || this instanceof hera.language.Goal ||
           this instanceof Must || this instanceof May || this instanceof K || this instanceof Consequence;
}

private boolean isDoubleOperandType() {
    return this instanceof Or || this instanceof And || this instanceof Impl || this instanceof AffectsPos ||
           this instanceof AffectsNeg || this instanceof Means || this instanceof Causes || this instanceof PCauses ||
           this instanceof SCauses || this instanceof Explains || this instanceof Prevents || this instanceof Intervention ||
           this instanceof Exists || this instanceof Forall || this instanceof Gt || this instanceof Geq;
}