public int check_constraints(int order_num, HashSet<Tuple> ts, String a, String b) {
    Tuple t = new Tuple(a, b);
    if (ts.contains(t)) {
        return 1;
    }
    Tuple t1 = new Tuple(b, a);
    if (ts.contains(t1)) {
        return 2;
    }

    HashSet<Tuple> hypothetical1 = cloneAndAdd(ts, new Tuple(a, b));
    HashSet<Tuple> hypothetical2 = cloneAndAdd(ts, new Tuple(b, a));

    boolean safeToAdd1 = hypothetical1 != null;
    boolean safeToAdd2 = hypothetical2 != null;

    if (!safeToAdd1 && !safeToAdd2) {
        return 6;
    }

    if (safeToAdd1 && safeToAdd2) {
        return evaluateBothSafe(order_num, hypothetical1, hypothetical2);
    } else if (safeToAdd1) {
        return evaluateSingleSafe(order_num, hypothetical1);
    } else {
        return evaluateSingleSafe(order_num, hypothetical2);
    }
}

private HashSet<Tuple> cloneAndAdd(HashSet<Tuple> ts, Tuple tuple) {
    HashSet<Tuple> clonedSet = (HashSet<Tuple>) ts.clone();
    if (add(clonedSet, tuple)) {
        return clonedSet;
    }
    return null;
}

private int evaluateBothSafe(int order_num, HashSet<Tuple> hypothetical1, HashSet<Tuple> hypothetical2) {
    boolean consistent1 = isConsistent(order_num, hypothetical1);
    boolean consistent2 = isConsistent(order_num, hypothetical2);

    if (consistent1 && consistent2) {
        return 5;
    } else if (consistent1) {
        return 4;
    } else if (consistent2) {
        return 3;
    } else {
        return 6;
    }
}

private int evaluateSingleSafe(int order_num, HashSet<Tuple> hypothetical) {
    if (isConsistent(order_num, hypothetical)) {
        return 4;
    }
    return 6;
}

private boolean isConsistent(int order_num, HashSet<Tuple> hypothetical) {
    switch (order_num) {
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