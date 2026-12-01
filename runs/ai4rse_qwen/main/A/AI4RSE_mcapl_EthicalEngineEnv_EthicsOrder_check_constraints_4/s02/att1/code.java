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
        return handleBothSafe(order_num, hypothetical, hypothetical2);
    } else if (safe_to_add1) {
        return handleOnlyFirstSafe(order_num, hypothetical);
    } else {
        return handleOnlySecondSafe(order_num, hypothetical2);
    }
}

private int handleBothSafe(int order_num, HashSet<Tuple> hypothetical, HashSet<Tuple> hypothetical2) {
    switch (order_num) {
        case 1:
            boolean hyp1Consistent = isHypotheticalConsistent(hypothetical, 1);
            boolean hyp2Consistent = isHypotheticalConsistent(hypothetical2, 1);
            
            if (hyp1Consistent && hyp2Consistent) {
                return 5;
            } else if (hyp1Consistent) {
                return 4;
            } else if (!hyp2Consistent) {
                return 6;
            } else {
                return 3;
            }
        case 2:
            boolean hyp1Consistent2 = isHypotheticalConsistent(hypothetical, 2);
            boolean hyp2Consistent2 = isHypotheticalConsistent(hypothetical2, 2);
            
            if (hyp1Consistent2 && hyp2Consistent2) {
                return 5;
            } else if (hyp1Consistent2) {
                return 4;
            } else if (!hyp2Consistent2) {
                return 6;
            } else {
                return 3;
            }
        case 3:
            boolean hyp1Consistent3 = isHypotheticalConsistent(hypothetical, 3);
            boolean hyp2Consistent3 = isHypotheticalConsistent(hypothetical2, 3);
            
            if (hyp1Consistent3 && hyp2Consistent3) {
                return 5;
            } else if (hyp1Consistent3) {
                return 4;
            } else if (!hyp2Consistent3) {
                return 6;
            } else {
                return 3;
            }
        default:
            boolean hyp1Consistent4 = isHypotheticalConsistent(hypothetical, 4);
            boolean hyp2Consistent4 = isHypotheticalConsistent(hypothetical2, 4);
            
            if (hyp1Consistent4 && hyp2Consistent4) {
                return 5;
            } else if (hyp1Consistent4) {
                return 4;
            } else if (!hyp2Consistent4) {
                return 6;
            } else {
                return 3;
            }
    }
}

private boolean isHypotheticalConsistent(HashSet<Tuple> hypothetical, int orderType) {
    switch (orderType) {
        case 1:
            return consistent(hypothetical, robot_obj_order, robot_danger_order, walking_time_order) &&
                   consistent(hypothetical, robot_obj_order, robot_danger_order, wait_time_order);
        case 2:
            return consistent(human_danger_order, hypothetical, robot_danger_order, walking_time_order) &&
                   consistent(human_danger_order, hypothetical, robot_danger_order, wait_time_order);
        case 3:
            return consistent(human_danger_order, robot_obj_order, hypothetical, walking_time_order) &&
                   consistent(human_danger_order, robot_obj_order, hypothetical, wait_time_order);
        default:
            return consistent(human_danger_order, robot_obj_order, robot_danger_order, hypothetical);
    }
}

private int handleOnlyFirstSafe(int order_num, HashSet<Tuple> hypothetical) {
    switch (order_num) {
        case 1:
            if (isHypotheticalConsistent(hypothetical, 1)) {
                System.err.println("g");
                return 4;
            } else {
                return 6;
            }
        case 2:
            if (isHypotheticalConsistent(hypothetical, 2)) {
                return 4;
            } else {
                return 6;
            }
        case 3:
            if (isHypotheticalConsistent(hypothetical, 3)) {
                return 4;
            } else {
                return 6;
            }
        default:
            if (isHypotheticalConsistent(hypothetical, 4)) {
                return 4;
            } else {
                return 6;
            }
    }
}

private int handleOnlySecondSafe(int order_num, HashSet<Tuple> hypothetical2) {
    switch (order_num) {
        case 1:
            if (!isHypotheticalConsistent(hypothetical2, 1)) {
                return 6;
            }
            return 3;
        case 2:
            if (!isHypotheticalConsistent(hypothetical2, 2)) {
                return 6;
            }
            return 3;
        case 3:
            if (!isHypotheticalConsistent(hypothetical2, 3)) {
                return 6;
            }
            return 3;
        default:
            if (!isHypotheticalConsistent(hypothetical2, 4)) {
                return 6;
            }
            return 3;
    }
}