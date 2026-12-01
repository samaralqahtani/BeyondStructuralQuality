public Unifier executeAction(String agName, Action act) throws AILexception {
		Unifier u = new Unifier();
		
		switch (act.getFunctor()) {
			case "move_to":
				handleMoveTo(agName, act);
				break;
			case "lift_rubble":
				handleLiftRubble(agName);
				break;
			case "drop":
				handleDrop(agName);
				break;
		}
		
		super.executeAction(agName, act);
		logWarningMessages();
		
		return u;
	}

	private void handleMoveTo(String agName, Action act) throws AILexception {
		double x = ((NumberTerm) act.getTerm(0)).solve();
		double y = ((NumberTerm) act.getTerm(1)).solve();
		
		updateRobotPosition(agName, x, y);
		checkAndAddRubblePercepts(agName);
		checkAndHandleWarningPercepts(agName);
	}

	private void updateRobotPosition(String agName, double x, double y) {
		Predicate oldPos = createAtPredicate(robot_x, robot_y);
		removePercept(agName, oldPos);
		
		Predicate newPos = createAtPredicate(x, y);
		addPercept(agName, newPos);
		
		robot_x = x;
		robot_y = y;
	}

	private Predicate createAtPredicate(double x, double y) {
		Predicate at = new Predicate("at");
		at.addTerm(new NumberTermImpl(x));
		at.addTerm(new NumberTermImpl(y));
		return at;
	}

	private void checkAndAddRubblePercepts(String agName) {
		if (!robot_rubble1 && isAtPosition(robot_x, robot_y, rubble1_x, rubble1_y)) {
			addPercept(agName, createRubblePredicate(rubble1_x, rubble1_y));
		}
		
		if (!robot_rubble2 && isAtPosition(robot_x, robot_y, rubble2_x, rubble2_y)) {
			addPercept(agName, createRubblePredicate(rubble2_x, rubble2_y));
		}
		
		if (!robot_rubble3 && isAtPosition(robot_x, robot_y, rubble3_x, rubble3_y)) {
			addPercept(agName, createRubblePredicate(rubble3_x, rubble3_y));
		}
	}

	private boolean isAtPosition(double robotX, double robotY, double targetX, double targetY) {
		return robotX == targetX && robotY == targetY;
	}

	private Predicate createRubblePredicate(double x, double y) {
		Predicate rubble = new Predicate("rubble");
		rubble.addTerm(new NumberTermImpl(x));
		rubble.addTerm(new NumberTermImpl(y));
		return rubble;
	}

	private void checkAndHandleWarningPercepts(String agName) {
		if (isAtPosition(robot_x, robot_y, siren_x, siren_y)) {
			warning_message = true;
			addPercept(agName, new Predicate("warning"));
		}
		
		if (isAtPosition(robot_x, robot_y, allclear_x, allclear_y)) {
			nowarning_message = true;
			removePercept(agName, new Predicate("warning"));
		}
	}

	private void handleLiftRubble(String agName) {
		if (robot_rubble1 || robot_rubble2) {
			return;
		}
		
		if (isAtPosition(robot_x, robot_y, rubble1_x, rubble1_y)) {
			liftSpecificRubble(agName, rubble1_x, rubble1_y, 1);
		} else if (isAtPosition(robot_x, robot_y, rubble2_x, rubble2_y)) {
			liftSpecificRubble(agName, rubble2_x, rubble2_y, 2);
		}
	}

	private void liftSpecificRubble(String agName, double x, double y, int rubbleNum) {
		Predicate rubble = createRubblePredicate(x, y);
		removePercept(agName, rubble);
		
		Predicate holding = new Predicate("holding");
		holding.addTerm(new Predicate("rubble"));
		addPercept(agName, holding);
		
		if (rubbleNum == 1) {
			robot_rubble1 = true;
		} else if (rubbleNum == 2) {
			robot_rubble2 = true;
		}
	}

	private void handleDrop(String agName) {
		if (robot_rubble1) {
			dropRubble(agName, 1);
		} else if (robot_rubble2) {
			dropRubble(agName, 2);
		}
	}

	private void dropRubble(String agName, int rubbleNum) {
		if (rubbleNum == 1) {
			robot_rubble1 = false;
			rubble1_x = robot_x;
			rubble1_y = robot_y;
		} else if (rubbleNum == 2) {
			robot_rubble2 = false;
			rubble2_x = robot_x;
			rubble2_y = robot_y;
		}
		
		Predicate holding = new Predicate("holding");
		holding.addTerm(new Predicate("rubble"));
		removePercept(agName, holding);
		
		Predicate rubble = createRubblePredicate(
			rubbleNum == 1 ? rubble1_x : rubble2_x,
			rubbleNum == 1 ? rubble1_y : rubble2_y
		);
		addPercept(agName, rubble);
	}

	private void logWarningMessages() {
		if (warning_message) {
			AJPFLogger.info(logname, "Warning is Sounding");
			warning_message = false;
		}
		
		if (nowarning_message) {
			AJPFLogger.info(logname, "Warning Ceases");
			nowarning_message = false;
		}
	}