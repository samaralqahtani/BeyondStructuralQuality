private int ordernum() {
    return switch (this) {
        case FormulaString ignored -> 0;
        case Atom ignored -> 1;
        case Not ignored -> 2;
        case Or ignored -> 3;
        case And ignored -> 4;
        case Impl ignored -> 5;
        case Affects ignored -> 6;
        case AffectsPos ignored -> 7;
        case AffectsNeg ignored -> 8;
        case I ignored -> 9;
        case hera.language.Goal ignored -> 10;
        case Means ignored -> 11;
        case Causes ignored -> 12;
        case PCauses ignored -> 13;
        case SCauses ignored -> 14;
        case Explains ignored -> 15;
        case Prevents ignored -> 16;
        case Intervention ignored -> 17;
        case Exists ignored -> 18;
        case Forall ignored -> 19;
        case Gt ignored -> 20;
        case Geq ignored -> 21;
        case Must ignored -> 22;
        case May ignored -> 23;
        case K ignored -> 24;
        case Consequence ignored -> 25;
        default -> 26;
    };
}