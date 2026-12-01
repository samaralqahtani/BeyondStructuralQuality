private int ordernum() {
    if (this instanceof FormulaString) {
        return 0;
    } else if (this instanceof Atom) {
        return 1;
    } else if (this instanceof Not) {
        return 2;
    } else if (this instanceof Or) {
        return 3;
    } else if (this instanceof And) {
        return 4;
    } else if (this instanceof Impl) {
        return 5;
    } else if (this instanceof Affects) {
        return 6;
    } else if (this instanceof AffectsPos) {
        return 7;
    } else if (this instanceof AffectsNeg) {
        return 8;
    } else if (this instanceof I) {
        return 9;
    } else if (this instanceof hera.language.Goal) {
        return 10;
    } else if (this instanceof Means) {
        return 11;
    } else if (this instanceof Causes) {
        return 12;
    } else if (this instanceof PCauses) {
        return 13;
    } else if (this instanceof SCauses) {
        return 14;
    } else if (this instanceof Explains) {
        return 15;
    } else if (this instanceof Prevents) {
        return 16;
    } else if (this instanceof Intervention) {
        return 17;
    } else if (this instanceof Exists) {
        return 18;
    } else if (this instanceof Forall) {
        return 19;
    } else if (this instanceof Gt) {
        return 20;
    } else if (this instanceof Geq) {
        return 21;
    } else if (this instanceof Must) {
        return 22;
    } else if (this instanceof May) {
        return 23;
    } else if (this instanceof K) {
        return 24;
    } else if (this instanceof Consequence) {
        return 25;
    } else {
        return 26;
    }
}