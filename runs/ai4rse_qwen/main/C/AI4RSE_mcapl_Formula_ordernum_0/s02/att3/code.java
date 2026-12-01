private int ordernum() {
    return switch (this.getClass().getSimpleName()) {
        case "FormulaString" -> 0;
        case "Atom" -> 1;
        case "Not" -> 2;
        case "Or" -> 3;
        case "And" -> 4;
        case "Impl" -> 5;
        case "Affects" -> 6;
        case "AffectsPos" -> 7;
        case "AffectsNeg" -> 8;
        case "I" -> 9;
        case "Goal" -> 10;
        case "Means" -> 11;
        case "Causes" -> 12;
        case "PCauses" -> 13;
        case "SCauses" -> 14;
        case "Explains" -> 15;
        case "Prevents" -> 16;
        case "Intervention" -> 17;
        case "Exists" -> 18;
        case "Forall" -> 19;
        case "Gt" -> 20;
        case "Geq" -> 21;
        case "Must" -> 22;
        case "May" -> 23;
        case "K" -> 24;
        case "Consequence" -> 25;
        default -> 26;
    };
}