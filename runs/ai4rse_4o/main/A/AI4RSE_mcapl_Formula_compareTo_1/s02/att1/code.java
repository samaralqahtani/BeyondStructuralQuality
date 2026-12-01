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

    if (isSingleOperandFormula(this) && isSingleOperandFormula(otherFormula)) {
        return f1.compareTo(otherFormula.f1);
    }

    if (isDoubleOperandFormula(this) && isDoubleOperandFormula(otherFormula)) {
        return compareDoubleOperandFormulas(otherFormula);
    }

    return this.toString().compareTo(otherFormula.toString());
}

private int compareFormulaStrings(FormulaString thisFormula, FormulaString otherFormula) {
    return thisFormula.getString().compareTo(otherFormula.getString());
}

private boolean isSingleOperandFormula(Object formula) {
    return formula instanceof Atom || formula instanceof Not || formula instanceof I || formula instanceof hera.language.Goal ||
           formula instanceof Must || formula instanceof May || formula instanceof K || formula instanceof Consequence;
}

private boolean isDoubleOperandFormula(Object formula) {
    return formula instanceof Or || formula instanceof And || formula instanceof Impl || formula instanceof AffectsPos ||
           formula instanceof AffectsNeg || formula instanceof Means || formula instanceof Causes || formula instanceof PCauses ||
           formula instanceof SCauses || formula instanceof Explains || formula instanceof Prevents || formula instanceof Intervention ||
           formula instanceof Exists || formula instanceof Forall || formula instanceof Gt || formula instanceof Geq;
}

private int compareDoubleOperandFormulas(Formula otherFormula) {
    int firstOperandComparison = f1.compareTo(otherFormula.f1);
    if (firstOperandComparison != 0) {
        return firstOperandComparison;
    }
    return f2.compareTo(otherFormula.f2);
}