public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
	TreeSet<Predicate> percepts = new TreeSet<Predicate>();

	if (!agName.equals("ag1")) {
		return percepts;
	}

	if (change_ag1) {
		if (testing_movement) {
			generateMovementPercepts(percepts);
		}
		if (testing_thrusters) {
			generateThrusterPercepts(percepts);
		}
	}

	change_ag1 = false;
	return percepts;
}

private void generateMovementPercepts(Set<Predicate> percepts) {
	if (formation_line) {
		addRandomPercept(percepts, plan_to_middle,
				"get_close_to(middle, plan_middle)");
		addRandomPercept(percepts, close_to_middle,
				"close_to(middle)");
	}

	if (formation_square) {
		addRandomPercept(percepts, plan_to_topleft,
				"get_close_to(topleft, plan_topleft)");
		addRandomPercept(percepts, close_to_topleft,
				"close_to(topleft)");
	}

	if (!allpositions) {
		return;
	}

	if (formation_line) {
		addRandomPercept(percepts, plan_to_left,
				"get_close_to(left, plan_left)");
		addRandomPercept(percepts, close_to_left,
				"close_to(left)");
		addRandomPercept(percepts, plan_to_right,
				"get_close_to(right, plan_right)");
		addRandomPercept(percepts, close_to_right,
				"close_to(right)");
	}

	if (formation_square) {
		addRandomPercept(percepts, plan_to_topright,
				"get_close_to(topright, plan_topright)");
		addRandomPercept(percepts, close_to_topright,
				"close_to(topright)");
		addRandomPercept(percepts, plan_to_bottomright,
				"get_close_to(bottomright, plan_bottomright)");
		addRandomPercept(percepts, close_to_bottomright,
				"close_to(bottomright)");
		addRandomPercept(percepts, plan_to_bottomleft,
				"get_close_to(bottomleft, plan_bottomleft)");
		addRandomPercept(percepts, close_to_bottomleft,
				"close_to(bottomleft)");
	}
}

private void generateThrusterPercepts(Set<Predicate> percepts) {
	addRandomPercept(percepts, broken_x, "broken x");

	if (allthrusters) {
		addRandomPercept(percepts, broken_y, "broken y");
		addRandomPercept(percepts, broken_z, "broken z");
	}

	addRandomPercept(percepts, thruster_line_1x, "thruster_line(x, 1)");

	if (allthrusters) {
		addRandomPercept(percepts, thruster_line_1y, "thruster_line(y, 1)");
		addRandomPercept(percepts, thruster_line_1z, "thruster_line(z, 1)");
	}
}

private void addRandomPercept(
		Set<Predicate> percepts,
		Predicate percept,
		String description) {
	boolean present = random_bool_generator.nextBoolean();
	AJPFLogger.info(
			"eass.verification.leo.LEOVerificationEnvironment",
			"Random ag1 " + description + ": " + present);

	if (present) {
		percepts.add(percept);
	}
}