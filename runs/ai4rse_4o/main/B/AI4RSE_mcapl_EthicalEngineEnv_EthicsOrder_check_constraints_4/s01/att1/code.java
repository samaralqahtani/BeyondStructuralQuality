public int check_constraints(int order_num, HashSet<Tuple> ts, String a, String b) {
    Tuple t = new Tuple(a, b);
    if (ts.contains(t)) return 1;

    Tuple t1 = new Tuple(b, a);
    if (ts.contains(t1)) return 2;

    HashSet<Tuple> hypothetical1 = cloneSetWithTuple(ts, t);
    HashSet<Tuple> hypothetical2 = cloneSetWithTuple(ts, t1);

    boolean safeToAdd1 = add(hypothetical1, t);
    boolean safeToAdd2 = add(hypothetical2, t1);

    if (!safeToAdd1 && !safeToAdd2) return 6;

    if (safeToAdd1 && safeToAdd2) {
        return evaluateBothSafe(order_num, hypothetical1, hypothetical2);
    } else if (safeToAdd1) {
        return evaluateSingleSafe(order_num, hypothetical1, true);
    } else {
        return evaluateSingleSafe(order_num, hypothetical2, false);
    }
}

private HashSet<Tuple> cloneSetWithTuple(HashSet<Tuple> original, Tuple tuple) {
    HashSet<Tuple> clonedSet = (HashSet<Tuple>) original.clone();
    clonedSet.add(tuple);
    return clonedSet;
}

private int evaluateBothSafe(int order_num, HashSet<Tuple> hypo1, HashSet<Tuple> hypo2) {
    if (isConsistent(order_num, hypo1) && isConsistent(order_num, hypo2)) {
        return 5;
    } else if (isConsistent(order_num, hypo1)) {
        return 4;
    } else if (isConsistent(order_num, hypo2)) {
        return 3;
    }
    return 6;
}

private int evaluateSingleSafe(int order_num, HashSet<Tuple> hypo, boolean isFirst) {
    if (isConsistent(order_num, hypo)) {
        return isFirst ? 4 : 3;
    }
    return 6;
}

private boolean isConsistent(int order_num, HashSet<Tuple> hypo) {
    switch (order_num) {
        case 1:
            return consistent(hypo, robot_obj_order, robot_danger_order, walking_time_order) &&
                   consistent(hypo, robot_obj_order, robot_danger_order, wait_time_order);
        case 2:
            return consistent(human_danger_order, hypo, robot_danger_order, walking_time_order) &&
                   consistent(human_danger_order, hypo, robot_danger_order, wait_time_order);
        case 3:
            return consistent(human_danger_order, robot_obj_order, hypo, walking_time_order) &&
                   consistent(human_danger_order, robot_obj_order, hypo, wait_time_order);
        default:
            return consistent(human_danger_order, robot_obj_order, robot_danger_order, hypo);
    }
}