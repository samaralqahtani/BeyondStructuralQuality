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
		
		handleWarningMessages();
		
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

	private void checkAndAddRubblePercepts(String agName) {
		if (robotAtRubble1() && !robot_rubble1) {
			Predicate rubble = createRubblePredicate(rubble1_x, rubble1_y);
			addPercept(agName, rubble);
		}
		
		if (robotAtRubble2() && !robot_rubble2) {
			Predicate rubble = createRubblePredicate(rubble2_x, rubble2_y);
			addPercept(agName, rubble);
		}

		if (robotAtRubble3() && !robot_rubble3) {
			Predicate rubble = createRubblePredicate(rubble3_x, rubble3_y);
			addPercept(agName, rubble);
		}
	}

	private void checkAndHandleWarningPercepts(String agName) {
		if (robotAtSiren()) {
			Predicate warning = new Predicate("warning");
			warning_message = true;
			addPercept(agName, warning);
		}

		if (robotAtAllClear()) {
			Predicate warning = new Predicate("warning");
			nowarning_message = true;
			removePercept(agName, warning);
		}
	}

	private void handleLiftRubble(String agName) {
		if (robotAtRubble1() && !robot_rubble1) {
			liftRubble1(agName);
		} else if (robotAtRubble2() && !robot_rubble2) {
			liftRubble2(agName);
		}
	}

	private void liftRubble1(String agName) {
		Predicate rubble = createRubblePredicate(rubble1_x, rubble1_y);
		removePercept(agName, rubble);
		
		Predicate holding = createHoldingRubblePredicate();
		addPercept(agName, holding);
		robot_rubble1 = true;
	}

	private void liftRubble2(String agName) {
		Predicate rubble = createRubblePredicate(rubble2_x, rubble2_y);
		removePercept(agName, rubble);
		
		Predicate holding = createHoldingRubblePredicate();
		addPercept(agName, holding);
		robot_rubble2 = true;
	}

	private void handleDrop(String agName) {
		if (robot_rubble1) {
			dropRubble1(agName);
		} else if (robot_rubble2) {
			dropRubble2(agName);
		}
	}

	private void dropRubble1(String agName) {
		robot_rubble1 = false;
		rubble1_x = robot_x;
		rubble1_y = robot_y;

		Predicate holding = createHoldingRubblePredicate();
		removePercept(agName, holding);
		
		Predicate rubble = createRubblePredicate(rubble1_x, rubble1_y);
		addPercept(agName, rubble);
	}

	private void dropRubble2(String agName) {
		robot_rubble2 = false;
		rubble2_x = robot_x;
		rubble2_y = robot_y;

		Predicate holding = createHoldingRubblePredicate();
		removePercept(agName, holding);
		
		Predicate rubble = createRubblePredicate(rubble2_x, rubble2_y);
		addPercept(agName, rubble);
	}

	private void handleWarningMessages() {
		if (warning_message) {
			AJPFLogger.info(logname, "Warning is Sounding");
			warning_message = false;
		}
		
		if (nowarning_message) {
			AJPFLogger.info(logname, "Warning Ceases");
			nowarning_message = false;
		}
	}

	private Predicate createAtPredicate(double x, double y) {
		Predicate at = new Predicate("at");
		at.addTerm(new NumberTermImpl(x));
		at.addTerm(new NumberTermImpl(y));
		return at;
	}

	private Predicate createRubblePredicate(double x, double y) {
		Predicate rubble = new Predicate("rubble");
		rubble.addTerm(new NumberTermImpl(x));
		rubble.addTerm(new NumberTermImpl(y));
		return rubble;
	}

	private Predicate createHoldingRubblePredicate() {
		Predicate holding = new Predicate("holding");
		holding.addTerm(new Predicate("rubble"));
		return holding;
	}

	private boolean robotAtRubble1() {
		return robot_x == rubble1_x && robot_y == rubble1_y;
	}

	private boolean robotAtRubble2() {
		return robot_x == rubble2_x && robot_y == rubble2_y;
	}

	private boolean robotAtRubble3() {
		return robot_x == rubble3_x && robot_y == rubble3_y;
	}

	private boolean robotAtSiren() {
		return robot_x == siren_x && robot_y == siren_y;
	}

	private boolean robotAtAllClear() {
		return robot_x == allclear_x && robot_y == allclear_y;
	}