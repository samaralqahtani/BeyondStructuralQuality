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
	boolean canAddForward = add(forwardOrder, forward);

	HashSet<Tuple> reverseOrder = new HashSet<>(ts);
	boolean canAddReverse = add(reverseOrder, reverse);

	if (!canAddForward && !canAddReverse) {
		return 6;
	}

	boolean forwardConsistent =
			canAddForward && isConsistentWithOtherOrders(order_num, forwardOrder);
	boolean reverseConsistent =
			canAddReverse && isConsistentWithOtherOrders(order_num, reverseOrder);

	if (forwardConsistent) {
		if (reverseConsistent) {
			return 5;
		}
		if (!canAddReverse && order_num == 1) {
			System.err.println("g");
		}
		return 4;
	}

	return reverseConsistent ? 3 : 6;
}

private boolean isConsistentWithOtherOrders(
		int order_num, HashSet<Tuple> candidateOrder) {
	switch (order_num) {
	case 1:
		return consistent(
					candidateOrder,
					robot_obj_order,
					robot_danger_order,
					walking_time_order)
				&& consistent(
					candidateOrder,
					robot_obj_order,
					robot_danger_order,
					wait_time_order);
	case 2:
		return consistent(
					human_danger_order,
					candidateOrder,
					robot_danger_order,
					walking_time_order)
				&& consistent(
					human_danger_order,
					candidateOrder,
					robot_danger_order,
					wait_time_order);
	case 3:
		return consistent(
					human_danger_order,
					robot_obj_order,
					candidateOrder,
					walking_time_order)
				&& consistent(
					human_danger_order,
					robot_obj_order,
					candidateOrder,
					wait_time_order);
	default:
		return consistent(
				human_danger_order,
				robot_obj_order,
				robot_danger_order,
				candidateOrder);
	}
}