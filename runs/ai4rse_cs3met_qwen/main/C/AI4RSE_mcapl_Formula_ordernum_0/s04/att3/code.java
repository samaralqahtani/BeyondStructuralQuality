private int ordernum() {
    // Using a switch statement with pattern matching would be ideal,
    // but since we're targeting Java 11, we'll use a cascading if-else
    // with early returns for better readability and maintainability
    
    if (this instanceof FormulaString) return 0;
    if (this instanceof Atom) return 1;
    if (this instanceof Not) return 2;
    if (this instanceof Or) return 3;
    if (this instanceof And) return 4;
    if (this instanceof Impl) return 5;
    if (this instanceof Affects) return 6;
    if (this instanceof AffectsPos) return 7;
    if (this instanceof AffectsNeg) return 8;
    if (this instanceof I) return 9;
    if (this instanceof hera.language.Goal) return 10;
    if (this instanceof Means) return 11;
    if (this instanceof Causes) return 12;
    if (this instanceof PCauses) return 13;
    if (this instanceof SCauses) return 14;
    if (this instanceof Explains) return 15;
    if (this instanceof Prevents) return 16;
    if (this instanceof Intervention) return 17;
    if (this instanceof Exists) return 18;
    if (this instanceof Forall) return 19;
    if (this instanceof Gt) return 20;
    if (this instanceof Geq) return 21;
    if (this instanceof Must) return 22;
    if (this instanceof May) return 23;
    if (this instanceof K) return 24;
    if (this instanceof Consequence) return 25;
    
    // Default case for any other Formula types
    return 26;
}