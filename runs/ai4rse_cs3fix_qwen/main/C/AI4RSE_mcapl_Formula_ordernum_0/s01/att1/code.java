private int ordernum() {
    return switch (this) {
        case FormulaString __ -> 0;
        case Atom __ -> 1;
        case Not __ -> 2;
        case Or __ -> 3;
        case And __ -> 4;
        case Impl __ -> 5;
        case Affects __ -> 6;
        case AffectsPos __ -> 7;
        case AffectsNeg __ -> 8;
        case I __ -> 9;
        case hera.language.Goal __ -> 10;
        case Means __ -> 11;
        case Causes __ -> 12;
        case PCauses __ -> 13;
        case SCauses __ -> 14;
        case Explains __ -> 15;
        case Prevents __ -> 16;
        case Intervention __ -> 17;
        case Exists __ -> 18;
        case Forall __ -> 19;
        case Gt __ -> 20;
        case Geq __ -> 21;
        case Must __ -> 22;
        case May __ -> 23;
        case K __ -> 24;
        case Consequence __ -> 25;
        default -> 26;
    };
}