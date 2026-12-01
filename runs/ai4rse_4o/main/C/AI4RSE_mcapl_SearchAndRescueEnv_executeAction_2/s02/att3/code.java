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
        default:
            super.executeAction(agName, act);
            break;
    }

    logWarnings();
    return u;
}

private void handleMoveTo(String agName, Action act) throws AILexception {
    double x = ((NumberTerm) act.getTerm(0)).solve();
    double y = ((NumberTerm) act.getTerm(1)).solve();

    updateRobotPosition(agName, x, y);
    checkAndAddRubblePercepts(agName, x, y);
    handleWarnings(agName, x, y);
}

private void updateRobotPosition(String agName, double x, double y) {
    updatePercept(agName, createAtPredicate(robot_x, robot_y), createAtPredicate(x, y));
    robot_x = x;
    robot_y = y;
}

private void checkAndAddRubblePercepts(String agName, double x, double y) {
    checkAndAddRubble(agName, x, y, rubble1_x, rubble1_y, robot_rubble1, 1);
    checkAndAddRubble(agName, x, y, rubble2_x, rubble2_y, robot_rubble2, 2);
    checkAndAddRubble(agName, x, y, rubble3_x, rubble3_y, robot_rubble3, 3);
}

private void checkAndAddRubble(String agName, double x, double y, double rubbleX, double rubbleY, boolean robotRubble, int rubbleIndex) {
    if (x == rubbleX && y == rubbleY && !robotRubble) {
        addPercept(agName, createRubblePredicate(rubbleX, rubbleY));
    }
}

private void handleWarnings(String agName, double x, double y) {
    if (x == siren_x && y == siren_y) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    } else if (x == allclear_x && y == allclear_y) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void handleLiftRubble(String agName) {
    if (robot_x == rubble1_x && robot_y == rubble1_y && !robot_rubble1) {
        liftRubble(agName, rubble1_x, rubble1_y, 1);
    } else if (robot_x == rubble2_x && robot_y == rubble2_y && !robot_rubble2) {
        liftRubble(agName, rubble2_x, rubble2_y, 2);
    }
}

private void liftRubble(String agName, double rubbleX, double rubbleY, int rubbleIndex) {
    updatePercept(agName, createRubblePredicate(rubbleX, rubbleY), createHoldingPredicate());
    setRobotRubbleState(rubbleIndex, true);
}

private void handleDrop(String agName) {
    if (robot_rubble1) {
        dropRubble(agName, 1);
    } else if (robot_rubble2) {
        dropRubble(agName, 2);
    }
}

private void dropRubble(String agName, int rubbleIndex) {
    double rubbleX = robot_x;
    double rubbleY = robot_y;

    setRobotRubbleState(rubbleIndex, false);
    updateRubblePosition(rubbleIndex, rubbleX, rubbleY);
    updatePercept(agName, createHoldingPredicate(), createRubblePredicate(rubbleX, rubbleY));
}

private void setRobotRubbleState(int rubbleIndex, boolean state) {
    switch (rubbleIndex) {
        case 1:
            robot_rubble1 = state;
            break;
        case 2:
            robot_rubble2 = state;
            break;
        case 3:
            robot_rubble3 = state;
            break;
    }
}

private void updateRubblePosition(int rubbleIndex, double x, double y) {
    switch (rubbleIndex) {
        case 1:
            rubble1_x = x;
            rubble1_y = y;
            break;
        case 2:
            rubble2_x = x;
            rubble2_y = y;
            break;
        case 3:
            rubble3_x = x;
            rubble3_y = y;
            break;
    }
}

private void updatePercept(String agName, Predicate oldPercept, Predicate newPercept) {
    if (oldPercept != null) {
        removePercept(agName, oldPercept);
    }
    if (newPercept != null) {
        addPercept(agName, newPercept);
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

private Predicate createHoldingPredicate() {
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    return holding;
}

private void logWarnings() {
    if (warning_message) {
        AJPFLogger.info(logname, "Warning is Sounding");
        warning_message = false;
    }

    if (nowarning_message) {
        AJPFLogger.info(logname, "Warning Ceases");
        nowarning_message = false;
    }
}