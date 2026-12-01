private static final int CONSTRAINED_FORWARD = 1;
private static final int CONSTRAINED_REVERSE = 2;
private static final int REVERSE_VALID = 3;
private static final int FORWARD_VALID = 4;
private static final int BOTH_VALID = 5;
private static final int NEITHER_VALID = 6;

public int check_constraints(int order_num, HashSet<Tuple> ts, String a, String b) {
    Tuple forward = new Tuple(a, b);
    if (ts.contains(forward)) {
        return CONSTRAINED_FORWARD;
    }

    Tuple reverse = new Tuple(b, a);
    if (ts.contains(reverse)) {
        return CONSTRAINED_REVERSE;
    }

    HashSet<Tuple> forwardConstraints = new HashSet<>(ts);
    boolean canAddForward = add(forwardConstraints, forward);

    HashSet<Tuple> reverseConstraints = new HashSet<>(ts);
    boolean canAddReverse = add(reverseConstraints, reverse);

    boolean forwardValid =
            canAddForward && isConsistentForOrder(order_num, forwardConstraints);
    boolean reverseValid =
            canAddReverse && isConsistentForOrder(order_num, reverseConstraints);

    return constraintResult(forwardValid, reverseValid);
}

private boolean isConsistentForOrder(
        int orderNum,
        HashSet<Tuple> candidateConstraints) {

    switch (orderNum) {
        case 1:
            return consistent(
                    candidateConstraints,
                    robot_obj_order,
                    robot_danger_order,
                    walking_time_order)
                    && consistent(
                    candidateConstraints,
                    robot_obj_order,
                    robot_danger_order,
                    wait_time_order);

        case 2:
            return consistent(
                    human_danger_order,
                    candidateConstraints,
                    robot_danger_order,
                    walking_time_order)
                    && consistent(
                    human_danger_order,
                    candidateConstraints,
                    robot_danger_order,
                    wait_time_order);

        case 3:
            return consistent(
                    human_danger_order,
                    robot_obj_order,
                    candidateConstraints,
                    walking_time_order)
                    && consistent(
                    human_danger_order,
                    robot_obj_order,
                    candidateConstraints,
                    wait_time_order);

        default:
            return consistent(
                    human_danger_order,
                    robot_obj_order,
                    robot_danger_order,
                    candidateConstraints);
    }
}

private int constraintResult(boolean forwardValid, boolean reverseValid) {
    if (forwardValid && reverseValid) {
        return BOTH_VALID;
    }
    if (forwardValid) {
        return FORWARD_VALID;
    }
    if (reverseValid) {
        return REVERSE_VALID;
    }
    return NEITHER_VALID;
}