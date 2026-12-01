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
    }

    return safeToAdd1 ? evaluateSingleSafe(order_num, hypothetical1) : evaluateSingleSafe(order_num, hypothetical2);
}

private HashSet<Tuple> cloneSetWithTuple(HashSet<Tuple> ts, Tuple t) {
    HashSet<Tuple> clonedSet = (HashSet<Tuple>) ts.clone();
    clonedSet.add(t);
    return clonedSet;
}

private int evaluateBothSafe(int order_num, HashSet<Tuple> hypo1, HashSet<Tuple> hypo2) {
    boolean consistent1 = isConsistent(order_num, hypo1);
    boolean consistent2 = isConsistent(order_num, hypo2);

    if (consistent1 && consistent2) return 5;
    if (consistent1) return 4;
    if (consistent2) return 3;
    return 6;
}

private int evaluateSingleSafe(int order_num, HashSet<Tuple> hypothetical) {
    return isConsistent(order_num, hypothetical) ? 4 : 6;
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