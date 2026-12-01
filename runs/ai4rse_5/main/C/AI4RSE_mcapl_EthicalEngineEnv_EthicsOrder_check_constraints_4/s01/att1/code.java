public int check_constraints(int order_num, HashSet<Tuple> ts, String a, String b) {
	Tuple forward = new Tuple(a, b);
	if (ts.contains(forward)) {
		return 1;
	}

	Tuple reverse = new Tuple(b, a);
	if (ts.contains(reverse)) {
		return 2;
	}

	HashSet<Tuple> forwardOrder = new HashSet<>(ts);
	boolean forwardSafe = add(forwardOrder, forward);

	HashSet<Tuple> reverseOrder = new HashSet<>(ts);
	boolean reverseSafe = add(reverseOrder, reverse);

	boolean forwardValid = forwardSafe
			&& isConsistentWithOrder(order_num, forwardOrder);
	boolean reverseValid = reverseSafe
			&& isConsistentWithOrder(order_num, reverseOrder);

	if (forwardValid && reverseValid) {
		return 5;
	}
	if (forwardValid) {
		if (!reverseSafe && order_num == 1) {
			System.err.println("g");
		}
		return 4;
	}
	if (reverseValid) {
		return 3;
	}
	return 6;
}

private boolean isConsistentWithOrder(int orderNum, Set<Tuple> candidate) {
	switch (orderNum) {
	case 1:
		return consistent(candidate, robot_obj_order, robot_danger_order, walking_time_order)
				&& consistent(candidate, robot_obj_order, robot_danger_order, wait_time_order);
	case 2:
		return consistent(human_danger_order, candidate, robot_danger_order, walking_time_order)
				&& consistent(human_danger_order, candidate, robot_danger_order, wait_time_order);
	case 3:
		return consistent(human_danger_order, robot_obj_order, candidate, walking_time_order)
				&& consistent(human_danger_order, robot_obj_order, candidate, wait_time_order);
	default:
		return consistent(human_danger_order, robot_obj_order, robot_danger_order, candidate);
	}
}