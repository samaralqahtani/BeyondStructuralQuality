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
                consistent(hypothetical, robot_obj_order, robot_danger_order, walking_time_order) &&
                consistent(hypothetical, robot_obj_order, robot_danger_order, wait_time_order),
                consistent(hypothetical2, robot_obj_order, robot_danger_order, walking_time_order) &&
                consistent(hypothetical2, robot_obj_order, robot_danger_order, wait_time_order)
            );
            
        case 2:
            return evaluateConsistencyCases(
                consistent(human_danger_order, hypothetical, robot_danger_order, walking_time_order) &&
                consistent(human_danger_order, hypothetical, robot_danger_order, wait_time_order),
                consistent(human_danger_order, hypothetical2, robot_danger_order, walking_time_order) &&
                consistent(human_danger_order, hypothetical2, robot_danger_order, wait_time_order)
            );
            
        case 3:
            return evaluateConsistencyCases(
                consistent(human_danger_order, robot_obj_order, hypothetical, walking_time_order) &&
                consistent(human_danger_order, robot_obj_order, hypothetical, wait_time_order),
                consistent(human_danger_order, robot_obj_order, hypothetical2, walking_time_order) &&
                consistent(human_danger_order, robot_obj_order, hypothetical2, wait_time_order)
            );
            
        default:
            return evaluateConsistencyCases(
                consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical),
                consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical2)
            );
    }
}

private int evaluateConsistencyCases(boolean firstConsistent, boolean secondConsistent) {
    if (firstConsistent && secondConsistent) {
        return 5;
    } else if (firstConsistent) {
        return 4;
    } else if (secondConsistent) {
        return 3;
    } else {
        return 6;
    }
}

private int handleOnlyFirstSafe(int order_num, HashSet<Tuple> hypothetical) {
    boolean isConsistent = false;
    
    switch (order_num) {
        case 1:
            isConsistent = consistent(hypothetical, robot_obj_order, robot_danger_order, walking_time_order) &&
                          consistent(hypothetical, robot_obj_order, robot_danger_order, wait_time_order);
            break;
        case 2:
            isConsistent = consistent(human_danger_order, hypothetical, robot_danger_order, walking_time_order) &&
                          consistent(human_danger_order, hypothetical, robot_danger_order, wait_time_order);
            break;
        case 3:
            isConsistent = consistent(human_danger_order, robot_obj_order, hypothetical, walking_time_order) &&
                          consistent(human_danger_order, robot_obj_order, hypothetical, wait_time_order);
            break;
        default:
            isConsistent = consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical);
            break;
    }
    
    if (isConsistent) {
        if (order_num == 1) {
            System.err.println("g");
        }
        return 4;
    }
    return 6;
}

private int handleOnlySecondSafe(int order_num, HashSet<Tuple> hypothetical2) {
    boolean isConsistent = true;
    
    switch (order_num) {
        case 1:
            isConsistent = consistent(hypothetical2, robot_obj_order, robot_danger_order, walking_time_order) &&
                          consistent(hypothetical2, robot_obj_order, robot_danger_order, wait_time_order);
            break;
        case 2:
            isConsistent = consistent(human_danger_order, hypothetical2, robot_danger_order, walking_time_order) &&
                          consistent(human_danger_order, hypothetical2, robot_danger_order, wait_time_order);
            break;
        case 3:
            isConsistent = consistent(human_danger_order, robot_obj_order, hypothetical2, walking_time_order) &&
                          consistent(human_danger_order, robot_obj_order, hypothetical2, wait_time_order);
            break;
        default:
            isConsistent = consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical2);
            break;
    }
    
    if (isConsistent) {
        return 3;
    }
    return 6;
}