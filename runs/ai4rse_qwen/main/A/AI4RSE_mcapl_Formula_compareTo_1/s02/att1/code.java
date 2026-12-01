public int compareTo(Object o) {
    if (!(o instanceof Formula)) {
        return 1;
    }
    
    Formula of = (Formula) o;
    if (ordernum() != of.ordernum()) {
        return Integer.compare(ordernum(), of.ordernum());
    }
    
    if (this instanceof FormulaString) {
        return compareFormulaString((FormulaString) this, (FormulaString) o);
    }
    
    if (isSingleFieldFormula()) {
        return compareSingleField(of);
    }
    
    if (isDoubleFieldFormula()) {
        return compareDoubleField(of);
    }
    
    // Cheating but I can't be bothered to set up compareTo on Terms
    return this.toString().compareTo(of.toString());
}

private int compareFormulaString(FormulaString thisString, FormulaString otherString) {
    return thisString.getString().compareTo(otherString.getString());
}

private boolean isSingleFieldFormula() {
    return this instanceof Atom || this instanceof Not || this instanceof I || this instanceof hera.language.Goal ||
           this instanceof Must || this instanceof May || this instanceof K || this instanceof Consequence;
}

private boolean isDoubleFieldFormula() {
    return this instanceof Or || this instanceof And || this instanceof Impl || this instanceof AffectsPos || 
           this instanceof AffectsNeg || this instanceof Means || this instanceof Causes || this instanceof PCauses ||
           this instanceof SCauses || this instanceof Explains || this instanceof Prevents || this instanceof Intervention ||
           this instanceof Exists || this instanceof Forall || this instanceof Gt || this instanceof Geq;
}

private int compareSingleField(Formula other) {
    return f1.compareTo(other.f1);
}

private int compareDoubleField(Formula other) {
    int result = f1.compareTo(other.f1);
    return result == 0 ? f2.compareTo(other.f2) : result;
}