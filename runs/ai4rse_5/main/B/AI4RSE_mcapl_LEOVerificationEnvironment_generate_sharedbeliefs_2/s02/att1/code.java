public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
	TreeSet<Predicate> percepts = new TreeSet<Predicate>();

	if (!"ag1".equals(AgName)) {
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
		generatePositionPercepts(
				percepts,
				"middle",
				plan_to_middle,
				close_to_middle);
	}

	if (formation_square) {
		generatePositionPercepts(
				percepts,
				"topleft",
				plan_to_topleft,
				close_to_topleft);
	}

	if (!allpositions) {
		return;
	}

	if (formation_line) {
		generatePositionPercepts(
				percepts,
				"left",
				plan_to_left,
				close_to_left);
		generatePositionPercepts(
				percepts,
				"right",
				plan_to_right,
				close_to_right);
	}

	if (formation_square) {
		generatePositionPercepts(
				percepts,
				"topright",
				plan_to_topright,
				close_to_topright);
		generatePositionPercepts(
				percepts,
				"bottomright",
				plan_to_bottomright,
				close_to_bottomright);
		generatePositionPercepts(
				percepts,
				"bottomleft",
				plan_to_bottomleft,
				close_to_bottomleft);
	}
}

private void generatePositionPercepts(
		Set<Predicate> percepts,
		String position,
		Literal planPercept,
		Literal closePercept) {
	addRandomPercept(
			percepts,
			planPercept,
			"Random ag1 get_close_to(" + position + ", plan_" + position + "): ");
	addRandomPercept(
			percepts,
			closePercept,
			"Random ag1 close_to(" + position + "): ");
}

private void generateThrusterPercepts(Set<Predicate> percepts) {
	addRandomPercept(percepts, broken_x, "Random ag1 broken x: ");

	if (allthrusters) {
		addRandomPercept(percepts, broken_y, "Random ag1 broken y: ");
		addRandomPercept(percepts, broken_z, "Random ag1 broken z: ");
	}

	addRandomPercept(
			percepts,
			thruster_line_1x,
			"Random ag1 thruster_line(x, 1): ");

	if (allthrusters) {
		addRandomPercept(
				percepts,
				thruster_line_1y,
				"Random ag1 thruster_line(y, 1): ");
		addRandomPercept(
				percepts,
				thruster_line_1z,
				"Random ag1 thruster_line(z, 1): ");
	}
}

private void addRandomPercept(
		Set<Predicate> percepts,
		Literal percept,
		String logMessage) {
	boolean enabled = random_bool_generator.nextBoolean();
	AJPFLogger.info(
			"eass.verification.leo.LEOVerificationEnvironment",
			logMessage + enabled);

	if (enabled) {
		percepts.add(percept);
	}
}