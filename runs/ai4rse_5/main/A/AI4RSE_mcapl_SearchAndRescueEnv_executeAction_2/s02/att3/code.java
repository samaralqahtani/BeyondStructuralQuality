public Unifier executeAction(String agName, Action act) throws AILexception {
	switch (act.getFunctor()) {
	case "move_to":
		moveRobot(agName, act);
		break;
	case "lift_rubble":
		liftRubble(agName);
		break;
	case "drop":
		dropRubble(agName);
		break;
	default:
		break;
	}

	super.executeAction(agName, act);
	logWarningChanges();

	return new Unifier();
}

private void moveRobot(String agName, Action act) {
	double x = ((NumberTerm) act.getTerm(0)).solve();
	double y = ((NumberTerm) act.getTerm(1)).solve();

	removePercept(agName, createLocatedPredicate("at", robot_x, robot_y));
	addPercept(agName, createLocatedPredicate("at", x, y));

	robot_x = x;
	robot_y = y;

	revealRubble(agName, rubble1_x, rubble1_y, robot_rubble1);
	revealRubble(agName, rubble2_x, rubble2_y, robot_rubble2);
	revealRubble(agName, rubble3_x, rubble3_y, robot_rubble3);
	updateWarningPercept(agName);
}

private void revealRubble(
		String agName, double rubbleX, double rubbleY, boolean carried) {
	if (!carried && isRobotAt(rubbleX, rubbleY)) {
		addPercept(
				agName,
				createLocatedPredicate("rubble", rubbleX, rubbleY));
	}
}

private void updateWarningPercept(String agName) {
	if (isRobotAt(siren_x, siren_y)) {
		warning_message = true;
		addPercept(agName, new Predicate("warning"));
	}

	if (isRobotAt(allclear_x, allclear_y)) {
		nowarning_message = true;
		removePercept(agName, new Predicate("warning"));
	}
}

private void liftRubble(String agName) {
	if (robot_x == rubble1_x) {
		liftFirstRubble(agName);
		return;
	}

	if (robot_x == rubble2_x) {
		liftSecondRubble(agName);
	}
}

private void liftFirstRubble(String agName) {
	if (robot_y != rubble1_y || robot_rubble1) {
		return;
	}

	removePercept(
			agName,
			createLocatedPredicate("rubble", rubble1_x, rubble1_y));
	addPercept(agName, createHoldingRubblePredicate());
	robot_rubble1 = true;
}

private void liftSecondRubble(String agName) {
	if (robot_y != rubble2_y || robot_rubble2) {
		return;
	}

	removePercept(
			agName,
			createLocatedPredicate("rubble", rubble2_x, rubble2_y));
	addPercept(agName, createHoldingRubblePredicate());
	robot_rubble2 = true;
}

private void dropRubble(String agName) {
	if (robot_rubble1) {
		dropFirstRubble(agName);
		return;
	}

	if (robot_rubble2) {
		dropSecondRubble(agName);
	}
}

private void dropFirstRubble(String agName) {
	robot_rubble1 = false;
	rubble1_x = robot_x;
	rubble1_y = robot_y;
	updatePerceptsAfterDrop(agName, rubble1_x, rubble1_y);
}

private void dropSecondRubble(String agName) {
	robot_rubble2 = false;
	rubble2_x = robot_x;
	rubble2_y = robot_y;
	updatePerceptsAfterDrop(agName, rubble2_x, rubble2_y);
}

private void updatePerceptsAfterDrop(
		String agName, double rubbleX, double rubbleY) {
	removePercept(agName, createHoldingRubblePredicate());
	addPercept(
			agName,
			createLocatedPredicate("rubble", rubbleX, rubbleY));
}

private void logWarningChanges() {
	if (warning_message) {
		AJPFLogger.info(logname, "Warning is Sounding");
		warning_message = false;
	}

	if (nowarning_message) {
		AJPFLogger.info(logname, "Warning Ceases");
		nowarning_message = false;
	}
}

private boolean isRobotAt(double x, double y) {
	return robot_x == x && robot_y == y;
}

private Predicate createLocatedPredicate(
		String functor, double x, double y) {
	Predicate predicate = new Predicate(functor);
	predicate.addTerm(new NumberTermImpl(x));
	predicate.addTerm(new NumberTermImpl(y));
	return predicate;
}

private Predicate createHoldingRubblePredicate() {
	Predicate holding = new Predicate("holding");
	holding.addTerm(new Predicate("rubble"));
	return holding;
}