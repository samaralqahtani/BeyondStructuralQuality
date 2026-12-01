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
            return evaluateConsistencyPairs(
                consistent(hypothetical, robot_obj_order, robot_danger_order, walking_time_order) &&
                consistent(hypothetical, robot_obj_order, robot_danger_order, wait_time_order),
                consistent(hypothetical2, robot_obj_order, robot_danger_order, walking_time_order) &&
                consistent(hypothetical2, robot_obj_order, robot_danger_order, wait_time_order)
            );
        case 2:
            return evaluateConsistencyPairs(
                consistent(human_danger_order, hypothetical, robot_danger_order, walking_time_order) &&
                consistent(human_danger_order, hypothetical, robot_danger_order, wait_time_order),
                consistent(human_danger_order, hypothetical2, robot_danger_order, walking_time_order) &&
                consistent(human_danger_order, hypothetical2, robot_danger_order, wait_time_order)
            );
        case 3:
            return evaluateConsistencyPairs(
                consistent(human_danger_order, robot_obj_order, hypothetical, walking_time_order) &&
                consistent(human_danger_order, robot_obj_order, hypothetical, wait_time_order),
                consistent(human_danger_order, robot_obj_order, hypothetical2, walking_time_order) &&
                consistent(human_danger_order, robot_obj_order, hypothetical2, wait_time_order)
            );
        default:
            return evaluateConsistencyPairs(
                consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical),
                consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical2)
            );
    }
}

private int evaluateConsistencyPairs(boolean firstConsistent, boolean secondConsistent) {
    if (firstConsistent && secondConsistent) {
        return 5;
    } else if (firstConsistent || secondConsistent) {
        return 4;
    } else {
        return 6;
    }
}

private int handleOnlyFirstSafe(int order_num, HashSet<Tuple> hypothetical) {
    boolean isConsistent = checkHypotheticalConsistency(order_num, hypothetical, true);
    return isConsistent ? 4 : 6;
}

private int handleOnlySecondSafe(int order_num, HashSet<Tuple> hypothetical2) {
    boolean isConsistent = checkHypotheticalConsistency(order_num, hypothetical2, false);
    return isConsistent ? 3 : 6;
}

private boolean checkHypotheticalConsistency(int order_num, HashSet<Tuple> hypothetical, boolean isFirst) {
    switch (order_num) {
        case 1:
            if (isFirst) {
                return consistent(hypothetical, robot_obj_order, robot_danger_order, walking_time_order) &&
                       consistent(hypothetical, robot_obj_order, robot_danger_order, wait_time_order);
            } else {
                return consistent(hypothetical, robot_obj_order, robot_danger_order, walking_time_order) &&
                       consistent(hypothetical, robot_obj_order, robot_danger_order, wait_time_order);
            }
        case 2:
            if (isFirst) {
                return consistent(human_danger_order, hypothetical, robot_danger_order, walking_time_order) &&
                       consistent(human_danger_order, hypothetical, robot_danger_order, wait_time_order);
            } else {
                return consistent(human_danger_order, hypothetical, robot_danger_order, walking_time_order) &&
                       consistent(human_danger_order, hypothetical, robot_danger_order, wait_time_order);
            }
        case 3:
            if (isFirst) {
                return consistent(human_danger_order, robot_obj_order, hypothetical, walking_time_order) &&
                       consistent(human_danger_order, robot_obj_order, hypothetical, wait_time_order);
            } else {
                return consistent(human_danger_order, robot_obj_order, hypothetical, walking_time_order) &&
                       consistent(human_danger_order, robot_obj_order, hypothetical, wait_time_order);
            }
        default:
            if (isFirst) {
                return consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical);
            } else {
                return consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical);
            }
    }
}