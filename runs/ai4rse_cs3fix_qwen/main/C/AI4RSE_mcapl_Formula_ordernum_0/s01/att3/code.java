private int ordernum() {
    // Using a switch expression with pattern matching for better readability and maintainability
    return switch (this) {
        case FormulaString formulaString -> 0;
        case Atom atom -> 1;
        case Not not -> 2;
        case Or or -> 3;
        case And and -> 4;
        case Impl impl -> 5;
        case Affects affects -> 6;
        case AffectsPos affectsPos -> 7;
        case AffectsNeg affectsNeg -> 8;
        case I i -> 9;
        case hera.language.Goal goal -> 10;
        case Means means -> 11;
        case Causes causes -> 12;
        case PCauses pCauses -> 13;
        case SCauses sCauses -> 14;
        case Explains explains -> 15;
        case Prevents prevents -> 16;
        case Intervention intervention -> 17;
        case Exists exists -> 18;
        case Forall forall -> 19;
        case Gt gt -> 20;
        case Geq geq -> 21;
        case Must must -> 22;
        case May may -> 23;
        case K k -> 24;
        case Consequence consequence -> 25;
        default -> 26;
    };
}