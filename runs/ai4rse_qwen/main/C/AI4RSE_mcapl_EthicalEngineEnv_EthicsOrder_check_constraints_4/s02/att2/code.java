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
        return evaluateBothAddable(order_num, hypothetical, hypothetical2);
    } else if (safe_to_add1) {
        return evaluateFirstAddable(order_num, hypothetical);
    } else {
        return evaluateSecondAddable(order_num, hypothetical2);
    }
}

private int evaluateBothAddable(int order_num, HashSet<Tuple> hyp1, HashSet<Tuple> hyp2) {
    switch (order_num) {
        case 1:
            return evaluateConsistencyPair(
                consistent(hyp1, robot_obj_order, robot_danger_order, walking_time_order) &&
                consistent(hyp1, robot_obj_order, robot_danger_order, wait_time_order),
                consistent(hyp2, robot_obj_order, robot_danger_order, walking_time_order) &&
                consistent(hyp2, robot_obj_order, robot_danger_order, wait_time_order)
            );
            
        case 2:
            return evaluateConsistencyPair(
                consistent(human_danger_order, hyp1, robot_danger_order, walking_time_order) &&
                consistent(human_danger_order, hyp1, robot_danger_order, wait_time_order),
                consistent(human_danger_order, hyp2, robot_danger_order, walking_time_order) &&
                consistent(human_danger_order, hyp2, robot_danger_order, wait_time_order)
            );
            
        case 3:
            return evaluateConsistencyPair(
                consistent(human_danger_order, robot_obj_order, hyp1, walking_time_order) &&
                consistent(human_danger_order, robot_obj_order, hyp1, wait_time_order),
                consistent(human_danger_order, robot_obj_order, hyp2, walking_time_order) &&
                consistent(human_danger_order, robot_obj_order, hyp2, wait_time_order)
            );
            
        default:
            return evaluateConsistencyPair(
                consistent(human_danger_order, robot_obj_order, robot_danger_order, hyp1),
                consistent(human_danger_order, robot_obj_order, robot_danger_order, hyp2)
            );
    }
}

private int evaluateFirstAddable(int order_num, HashSet<Tuple> hyp1) {
    boolean isConsistent;
    
    switch (order_num) {
        case 1:
            isConsistent = consistent(hyp1, robot_obj_order, robot_danger_order, walking_time_order) &&
                          consistent(hyp1, robot_obj_order, robot_danger_order, wait_time_order);
            break;
        case 2:
            isConsistent = consistent(human_danger_order, hyp1, robot_danger_order, walking_time_order) &&
                          consistent(human_danger_order, hyp1, robot_danger_order, wait_time_order);
            break;
        case 3:
            isConsistent = consistent(human_danger_order, robot_obj_order, hyp1, walking_time_order) &&
                          consistent(human_danger_order, robot_obj_order, hyp1, wait_time_order);
            break;
        default:
            isConsistent = consistent(human_danger_order, robot_obj_order, robot_danger_order, hyp1);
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

private int evaluateSecondAddable(int order_num, HashSet<Tuple> hyp2) {
    boolean isConsistent;
    
    switch (order_num) {
        case 1:
            isConsistent = consistent(hyp2, robot_obj_order, robot_danger_order, walking_time_order) &&
                          consistent(hyp2, robot_obj_order, robot_danger_order, wait_time_order);
            break;
        case 2:
            isConsistent = consistent(human_danger_order, hyp2, robot_danger_order, walking_time_order) &&
                          consistent(human_danger_order, hyp2, robot_danger_order, wait_time_order);
            break;
        case 3:
            isConsistent = consistent(human_danger_order, robot_obj_order, hyp2, walking_time_order) &&
                          consistent(human_danger_order, robot_obj_order, hyp2, wait_time_order);
            break;
        default:
            isConsistent = consistent(human_danger_order, robot_obj_order, robot_danger_order, hyp2);
            break;
    }
    
    return isConsistent ? 3 : 6;
}

private int evaluateConsistencyPair(boolean firstConsistent, boolean secondConsistent) {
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