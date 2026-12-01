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

    if (isSingleOperandType(this) && isSingleOperandType(otherFormula)) {
        return f1.compareTo(otherFormula.f1);
    }

    if (isDoubleOperandType(this) && isDoubleOperandType(otherFormula)) {
        return compareDoubleOperandFormulas(otherFormula);
    }

    return this.toString().compareTo(otherFormula.toString());
}

private int compareFormulaStrings(FormulaString thisFormula, FormulaString otherFormula) {
    return thisFormula.getString().compareTo(otherFormula.getString());
}

private boolean isSingleOperandType(Object obj) {
    return obj instanceof Atom || obj instanceof Not || obj instanceof I || obj instanceof hera.language.Goal ||
           obj instanceof Must || obj instanceof May || obj instanceof K || obj instanceof Consequence;
}

private boolean isDoubleOperandType(Object obj) {
    return obj instanceof Or || obj instanceof And || obj instanceof Impl || obj instanceof AffectsPos ||
           obj instanceof AffectsNeg || obj instanceof Means || obj instanceof Causes || obj instanceof PCauses ||
           obj instanceof SCauses || obj instanceof Explains || obj instanceof Prevents || obj instanceof Intervention ||
           obj instanceof Exists || obj instanceof Forall || obj instanceof Gt || obj instanceof Geq;
}

private int compareDoubleOperandFormulas(Formula otherFormula) {
    int firstOperandComparison = f1.compareTo(otherFormula.f1);
    if (firstOperandComparison != 0) {
        return firstOperandComparison;
    }
    return f2.compareTo(otherFormula.f2);
}