public int check_constraints(int order_num, HashSet<Tuple> ts, String a, String b) {
    Tuple t = new Tuple(a, b);
    if (ts.contains(t)) {
        return 1;
    }
    Tuple t1 = new Tuple(b, a);
    if (ts.contains(t1)) {
        return 2;
    }

    HashSet<Tuple> hypothetical = (HashSet<Tuple>) ts.clone();
    boolean safe_to_add1 = add(hypothetical, new Tuple(a, b));

    HashSet<Tuple> hypothetical2 = (HashSet<Tuple>) ts.clone();
    boolean safe_to_add2 = add(hypothetical2, new Tuple(b, a));

    if (!safe_to_add1 && !safe_to_add2) {
        return 6;
    }

    if (safe_to_add1 && safe_to_add2) {
        return handleBothSafeToAdd(order_num, hypothetical, hypothetical2);
    } else if (safe_to_add1) {
        return handleOnlyFirstSafe(order_num, hypothetical);
    } else {
        return handleOnlySecondSafe(order_num, hypothetical2);
    }
}

private int handleBothSafeToAdd(int order_num, HashSet<Tuple> hypothetical, HashSet<Tuple> hypothetical2) {
    switch (order_num) {
        case 1:
            return evaluateConsistency(
                hypothetical, robot_obj_order, robot_danger_order, walking_time_order, wait_time_order,
                hypothetical2, robot_obj_order, robot_danger_order, walking_time_order, wait_time_order);

        case 2:
            return evaluateConsistency(
                human_danger_order, hypothetical, robot_danger_order, walking_time_order, wait_time_order,
                human_danger_order, hypothetical2, robot_danger_order, walking_time_order, wait_time_order);

        case 3:
            return evaluateConsistency(
                human_danger_order, robot_obj_order, hypothetical, walking_time_order, wait_time_order,
                human_danger_order, robot_obj_order, hypothetical2, walking_time_order, wait_time_order);

        default:
            return evaluateConsistency(
                human_danger_order, robot_obj_order, robot_danger_order, hypothetical, null,
                human_danger_order, robot_obj_order, robot_danger_order, hypothetical2, null);
    }
}

private int handleOnlyFirstSafe(int order_num, HashSet<Tuple> hypothetical) {
    switch (order_num) {
        case 1:
            if (consistent(hypothetical, robot_obj_order, robot_danger_order, walking_time_order) &&
                consistent(hypothetical, robot_obj_order, robot_danger_order, wait_time_order)) {
                System.err.println("g");
                return 4;
            }
            return 6;

        case 2:
            if (consistent(human_danger_order, hypothetical, robot_danger_order, walking_time_order) &&
                consistent(human_danger_order, hypothetical, robot_danger_order, wait_time_order)) {
                return 4;
            }
            return 6;

        case 3:
            if (consistent(human_danger_order, robot_obj_order, hypothetical, walking_time_order) &&
                consistent(human_danger_order, robot_obj_order, hypothetical, wait_time_order)) {
                return 4;
            }
            return 6;

        default:
            if (consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical)) {
                return 4;
            }
            return 6;
    }
}

private int handleOnlySecondSafe(int order_num, HashSet<Tuple> hypothetical2) {
    switch (order_num) {
        case 1:
            if (!consistent(hypothetical2, robot_obj_order, robot_danger_order, walking_time_order) ||
                !consistent(hypothetical2, robot_obj_order, robot_danger_order, wait_time_order)) {
                return 6;
            }
            return 3;

        case 2:
            if (!consistent(human_danger_order, hypothetical2, robot_danger_order, walking_time_order) ||
                !consistent(human_danger_order, hypothetical2, robot_danger_order, wait_time_order)) {
                return 6;
            }
            return 3;

        case 3:
            if (!consistent(human_danger_order, robot_obj_order, hypothetical2, walking_time_order) ||
                !consistent(human_danger_order, robot_obj_order, hypothetical2, wait_time_order)) {
                return 6;
            }
            return 3;

        default:
            if (!consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical2)) {
                return 6;
            }
            return 3;
    }
}

private int evaluateConsistency(
        Set<Tuple> h1, Set<Tuple> rObj1, Set<Tuple> rDanger1, Set<Tuple> walk1, Set<Tuple> wait1,
        Set<Tuple> h2, Set<Tuple> rObj2, Set<Tuple> rDanger2, Set<Tuple> walk2, Set<Tuple> wait2) {
    
    boolean consistent1 = (wait1 == null) ? 
        consistent(h1, rObj1, rDanger1, walk1) :
        consistent(h1, rObj1, rDanger1, walk1) && consistent(h1, rObj1, rDanger1, wait1);
        
    boolean consistent2 = (wait2 == null) ?
        consistent(h2, rObj2, rDanger2, walk2) :
        consistent(h2, rObj2, rDanger2, walk2) && consistent(h2, rObj2, rDanger2, wait2);

    if (consistent1 && consistent2) {
        return 5;
    } else if (consistent1) {
        return 4;
    } else if (!consistent2) {
        return 6;
    }
    return 3;
}