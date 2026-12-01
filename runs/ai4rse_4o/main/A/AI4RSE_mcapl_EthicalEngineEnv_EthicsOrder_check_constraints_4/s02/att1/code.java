public int checkConstraints(int orderNum, HashSet<Tuple> ts, String a, String b) {
    Tuple t = new Tuple(a, b);
    Tuple t1 = new Tuple(b, a);

    if (ts.contains(t)) return 1;
    if (ts.contains(t1)) return 2;

    HashSet<Tuple> hypothetical1 = cloneAndAdd(ts, t);
    HashSet<Tuple> hypothetical2 = cloneAndAdd(ts, t1);

    boolean safeToAdd1 = hypothetical1 != null;
    boolean safeToAdd2 = hypothetical2 != null;

    if (!safeToAdd1 && !safeToAdd2) return 6;

    if (safeToAdd1 && safeToAdd2) {
        return evaluateBothSafe(orderNum, hypothetical1, hypothetical2);
    } else if (safeToAdd1) {
        return evaluateSingleSafe(orderNum, hypothetical1);
    } else {
        return evaluateSingleSafe(orderNum, hypothetical2);
    }
}

private HashSet<Tuple> cloneAndAdd(HashSet<Tuple> ts, Tuple tuple) {
    HashSet<Tuple> clonedSet = (HashSet<Tuple>) ts.clone();
    return add(clonedSet, tuple) ? clonedSet : null;
}

private int evaluateBothSafe(int orderNum, HashSet<Tuple> hypo1, HashSet<Tuple> hypo2) {
    boolean hypo1Consistent = isConsistent(orderNum, hypo1);
    boolean hypo2Consistent = isConsistent(orderNum, hypo2);

    if (hypo1Consistent && hypo2Consistent) return 5;
    if (hypo1Consistent) return 4;
    if (!hypo2Consistent) return 6;
    return 3;
}

private int evaluateSingleSafe(int orderNum, HashSet<Tuple> hypo) {
    return isConsistent(orderNum, hypo) ? 4 : 6;
}

private boolean isConsistent(int orderNum, HashSet<Tuple> hypo) {
    switch (orderNum) {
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