public int compareTo(Object o) {
    if (!(o instanceof Formula)) {
        return 1;
    }

    Formula other = (Formula) o;
    int orderComparison = Integer.compare(ordernum(), other.ordernum());
    if (orderComparison != 0) {
        return orderComparison;
    }

    if (this instanceof FormulaString) {
        return ((FormulaString) this).getString()
                .compareTo(((FormulaString) other).getString());
    }

    if (isUnaryFormula()) {
        return f1.compareTo(other.f1);
    }

    if (isBinaryFormula()) {
        int firstComparison = f1.compareTo(other.f1);
        return firstComparison != 0
                ? firstComparison
                : f2.compareTo(other.f2);
    }

    return toString().compareTo(other.toString());
}

private boolean isUnaryFormula() {
    return this instanceof Atom
            || this instanceof Not
            || this instanceof I
            || this instanceof hera.language.Goal
            || this instanceof Must
            || this instanceof May
            || this instanceof K
            || this instanceof Consequence;
}

private boolean isBinaryFormula() {
    return this instanceof Or
            || this instanceof And
            || this instanceof Impl
            || this instanceof AffectsPos
            || this instanceof AffectsNeg
            || this instanceof Means
            || this instanceof Causes
            || this instanceof PCauses
            || this instanceof SCauses
            || this instanceof Explains
            || this instanceof Prevents
            || this instanceof Intervention
            || this instanceof Exists
            || this instanceof Forall
            || this instanceof Gt
            || this instanceof Geq;
}