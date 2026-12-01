public int check_constraints(int order_num, HashSet<Tuple> ts, String a, String b) {
    Tuple forward = new Tuple(a, b);
    if (ts.contains(forward)) {
        return 1;
    }

    Tuple reverse = new Tuple(b, a);
    if (ts.contains(reverse)) {
        return 2;
    }

    HashSet<Tuple> forwardConstraints = new HashSet<>(ts);
    boolean canAddForward = add(forwardConstraints, forward);

    HashSet<Tuple> reverseConstraints = new HashSet<>(ts);
    boolean canAddReverse = add(reverseConstraints, reverse);

    if (!canAddForward && !canAddReverse) {
        return 6;
    }

    boolean forwardConsistent =
            canAddForward && isConsistentForOrder(order_num, forwardConstraints);
    boolean reverseConsistent =
            canAddReverse && isConsistentForOrder(order_num, reverseConstraints);

    if (forwardConsistent && reverseConsistent) {
        return 5;
    }
    if (forwardConsistent) {
        return 4;
    }
    if (reverseConsistent) {
        return 3;
    }
    return 6;
}

private boolean isConsistentForOrder(int order_num, HashSet<Tuple> constraints) {
    switch (order_num) {
        case 1:
            return consistent(
                    constraints,
                    robot_obj_order,
                    robot_danger_order,
                    walking_time_order)
                && consistent(
                    constraints,
                    robot_obj_order,
                    robot_danger_order,
                    wait_time_order);

        case 2:
            return consistent(
                    human_danger_order,
                    constraints,
                    robot_danger_order,
                    walking_time_order)
                && consistent(
                    human_danger_order,
                    constraints,
                    robot_danger_order,
                    wait_time_order);

        case 3:
            return consistent(
                    human_danger_order,
                    robot_obj_order,
                    constraints,
                    walking_time_order)
                && consistent(
                    human_danger_order,
                    robot_obj_order,
                    constraints,
                    wait_time_order);

        default:
            return consistent(
                    human_danger_order,
                    robot_obj_order,
                    robot_danger_order,
                    constraints);
    }
}