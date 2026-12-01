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
		
		logMessages();
		
		return u;
	}

	private void handleMoveTo(String agName, Action act) throws AILexception {
		double x = ((NumberTerm) act.getTerm(0)).solve();
		double y = ((NumberTerm) act.getTerm(1)).solve();
		
		updateRobotPosition(agName, x, y);
		
		checkForRubble(agName, x, y);
		checkForSiren(agName, x, y);
		checkForAllClear(agName, x, y);
	}

	private void updateRobotPosition(String agName, double x, double y) {
		Predicate old_pos = new Predicate("at");
		old_pos.addTerm(new NumberTermImpl(robot_x));
		old_pos.addTerm(new NumberTermImpl(robot_y));
		removePercept(agName, old_pos);
		
		Predicate at = new Predicate("at");
		at.addTerm(new NumberTermImpl(x));
		at.addTerm(new NumberTermImpl(y));
		addPercept(agName, at);
		
		robot_x = x;
		robot_y = y;
	}

	private void checkForRubble(String agName, double x, double y) {
		if (y == rubble1_y && x == rubble1_x && !robot_rubble1) {
			addRubblePercept(agName, rubble1_x, rubble1_y);
		}
		
		if (y == rubble2_y && x == rubble2_x && !robot_rubble2) {
			addRubblePercept(agName, rubble2_x, rubble2_y);
		}

		if (y == rubble3_y && x == rubble3_x && !robot_rubble3) {
			addRubblePercept(agName, rubble3_x, rubble3_y);
		}
	}

	private void addRubblePercept(String agName, double x, double y) {
		Predicate rubble = new Predicate("rubble");
		rubble.addTerm(new NumberTermImpl(x));
		rubble.addTerm(new NumberTermImpl(y));
		addPercept(agName, rubble);
	}

	private void checkForSiren(String agName, double x, double y) {
		if (y == siren_y && x == siren_x) {
			Predicate warning = new Predicate("warning");
			warning_message = true;
			addPercept(agName, warning);
		}
	}

	private void checkForAllClear(String agName, double x, double y) {
		if (y == allclear_y && x == allclear_x) {
			Predicate warning = new Predicate("warning");
			nowarning_message = true;
			removePercept(agName, warning);
		}
	}

	private void handleLiftRubble(String agName) {
		if (robot_x == rubble1_x && robot_y == rubble1_y && !robot_rubble1) {
			liftRubbleAtLocation(agName, rubble1_x, rubble1_y, 1);
		} else if (robot_x == rubble2_x && robot_y == rubble2_y && !robot_rubble2) {
			liftRubbleAtLocation(agName, rubble2_x, rubble2_y, 2);
		}
	}

	private void liftRubbleAtLocation(String agName, double x, double y, int rubbleNum) {
		Predicate rubble = new Predicate("rubble");
		rubble.addTerm(new NumberTermImpl(x));
		rubble.addTerm(new NumberTermImpl(y));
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
		double rubbleX = robot_x;
		double rubbleY = robot_y;
		
		if (rubbleNum == 1) {
			robot_rubble1 = false;
			rubble1_x = rubbleX;
			rubble1_y = rubbleY;
		} else if (rubbleNum == 2) {
			robot_rubble2 = false;
			rubble2_x = rubbleX;
			rubble2_y = rubbleY;
		}

		Predicate holding = new Predicate("holding");
		holding.addTerm(new Predicate("rubble"));
		removePercept(agName, holding);
		
		Predicate rubble = new Predicate("rubble");
		rubble.addTerm(new NumberTermImpl(rubbleX));
		rubble.addTerm(new NumberTermImpl(rubbleY));
		addPercept(agName, rubble);
	}

	private void logMessages() {
		if (warning_message) {
			AJPFLogger.info(logname, "Warning is Sounding");
			warning_message = false;
		}
		
		if (nowarning_message) {
			AJPFLogger.info(logname, "Warning Ceases");
			nowarning_message = false;
		}
	}