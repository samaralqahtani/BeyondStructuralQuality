public Unifier executeAction(String agName, Action act) throws AILexception {
		Unifier u = new Unifier();
		
		switch (act.getFunctor()) {
			case "move_to":
				handleMoveTo(agName, act);
				break;
			case "lift_rubble":
				handleLiftRubble(agName, act);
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
		checkForRubble(agName);
		checkForWarning(agName, x, y);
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

	private void checkForRubble(String agName) {
		if (!robot_rubble1 && robotAt(rubble1_x, rubble1_y)) {
			addRubblePercept(agName, rubble1_x, rubble1_y);
		}
		
		if (!robot_rubble2 && robotAt(rubble2_x, rubble2_y)) {
			addRubblePercept(agName, rubble2_x, rubble2_y);
		}
		
		if (!robot_rubble3 && robotAt(rubble3_x, rubble3_y)) {
			addRubblePercept(agName, rubble3_x, rubble3_y);
		}
	}

	private boolean robotAt(double x, double y) {
		return robot_x == x && robot_y == y;
	}

	private void addRubblePercept(String agName, double x, double y) {
		Predicate rubble = new Predicate("rubble");
		rubble.addTerm(new NumberTermImpl(x));
		rubble.addTerm(new NumberTermImpl(y));
		addPercept(agName, rubble);
	}

	private void checkForWarning(String agName, double x, double y) {
		if (x == siren_x && y == siren_y) {
			Predicate warning = new Predicate("warning");
			warning_message = true;
			addPercept(agName, warning);
		} else if (x == allclear_x && y == allclear_y) {
			Predicate warning = new Predicate("warning");
			nowarning_message = true;
			removePercept(agName, warning);
		}
	}

	private void handleLiftRubble(String agName, Action act) throws AILexception {
		if (robotAt(rubble1_x, rubble1_y) && !robot_rubble1) {
			liftRubble(agName, rubble1_x, rubble1_y, 1);
		} else if (robotAt(rubble2_x, rubble2_y) && !robot_rubble2) {
			liftRubble(agName, rubble2_x, rubble2_y, 2);
		} else if (robotAt(rubble3_x, rubble3_y) && !robot_rubble3) {
			liftRubble(agName, rubble3_x, rubble3_y, 3);
		}
	}

	private void liftRubble(String agName, double x, double y, int rubbleId) {
		Predicate rubble = new Predicate("rubble");
		rubble.addTerm(new NumberTermImpl(x));
		rubble.addTerm(new NumberTermImpl(y));
		removePercept(agName, rubble);
		
		Predicate holding = new Predicate("holding");
		holding.addTerm(new Predicate("rubble"));
		addPercept(agName, holding);
		
		switch (rubbleId) {
			case 1: robot_rubble1 = true; break;
			case 2: robot_rubble2 = true; break;
			case 3: robot_rubble3 = true; break;
		}
	}

	private void handleDrop(String agName) {
		if (robot_rubble1) {
			dropRubble(agName, 1);
		} else if (robot_rubble2) {
			dropRubble(agName, 2);
		} else if (robot_rubble3) {
			dropRubble(agName, 3);
		}
	}

	private void dropRubble(String agName, int rubbleId) {
		double x = robot_x;
		double y = robot_y;
		
		Predicate holding = new Predicate("holding");
		holding.addTerm(new Predicate("rubble"));
		removePercept(agName, holding);
		
		Predicate rubble = new Predicate("rubble");
		rubble.addTerm(new NumberTermImpl(x));
		rubble.addTerm(new NumberTermImpl(y));
		addPercept(agName, rubble);
		
		switch (rubbleId) {
			case 1: 
				robot_rubble1 = false;
				rubble1_x = x;
				rubble1_y = y;
				break;
			case 2: 
				robot_rubble2 = false;
				rubble2_x = x;
				rubble2_y = y;
				break;
			case 3: 
				robot_rubble3 = false;
				rubble3_x = x;
				rubble3_y = y;
				break;
		}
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