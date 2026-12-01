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
            return evaluateConsistencyCases(
                hypothetical, robot_obj_order, robot_danger_order, walking_time_order,
                hypothetical, robot_obj_order, robot_danger_order, wait_time_order,
                hypothetical2, robot_obj_order, robot_danger_order, walking_time_order,
                hypothetical2, robot_obj_order, robot_danger_order, wait_time_order
            );
        case 2:
            return evaluateConsistencyCases(
                human_danger_order, hypothetical, robot_danger_order, walking_time_order,
                human_danger_order, hypothetical, robot_danger_order, wait_time_order,
                human_danger_order, hypothetical2, robot_danger_order, walking_time_order,
                human_danger_order, hypothetical2, robot_danger_order, wait_time_order
            );
        case 3:
            return evaluateConsistencyCases(
                human_danger_order, robot_obj_order, hypothetical, walking_time_order,
                human_danger_order, robot_obj_order, hypothetical, wait_time_order,
                human_danger_order, robot_obj_order, hypothetical2, walking_time_order,
                human_danger_order, robot_obj_order, hypothetical2, wait_time_order
            );
        default:
            return evaluateConsistencyCases(
                human_danger_order, robot_obj_order, robot_danger_order, hypothetical,
                human_danger_order, robot_obj_order, robot_danger_order, hypothetical,
                human_danger_order, robot_obj_order, robot_danger_order, hypothetical2,
                human_danger_order, robot_obj_order, robot_danger_order, hypothetical2
            );
    }
}

private int evaluateConsistencyCases(
        Set<Tuple> hyp1a, Set<Tuple> hyp1b, Set<Tuple> hyp1c, Set<Tuple> hyp1d,
        Set<Tuple> hyp2a, Set<Tuple> hyp2b, Set<Tuple> hyp2c, Set<Tuple> hyp2d,
        Set<Tuple> hyp3a, Set<Tuple> hyp3b, Set<Tuple> hyp3c, Set<Tuple> hyp3d,
        Set<Tuple> hyp4a, Set<Tuple> hyp4b, Set<Tuple> hyp4c, Set<Tuple> hyp4d) {
    
    boolean firstPairConsistent = consistent(hyp1a, hyp1b, hyp1c, hyp1d) && consistent(hyp2a, hyp2b, hyp2c, hyp2d);
    boolean secondPairConsistent = consistent(hyp3a, hyp3b, hyp3c, hyp3d) && consistent(hyp4a, hyp4b, hyp4c, hyp4d);
    
    if (firstPairConsistent && secondPairConsistent) {
        return 5;
    } else if (firstPairConsistent) {
        return 4;
    } else if (secondPairConsistent) {
        return 3;
    } else {
        return 6;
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
            break;
        case 2:
            if (consistent(human_danger_order, hypothetical, robot_danger_order, walking_time_order) &&
                consistent(human_danger_order, hypothetical, robot_danger_order, wait_time_order)) {
                return 4;
            }
            break;
        case 3:
            if (consistent(human_danger_order, robot_obj_order, hypothetical, walking_time_order) &&
                consistent(human_danger_order, robot_obj_order, hypothetical, wait_time_order)) {
                return 4;
            }
            break;
        default:
            if (consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical)) {
                return 4;
            }
            break;
    }
    return 6;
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