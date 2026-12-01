public Unifier executeAction(String agName, Action act) throws AILexception {
    Unifier u = new Unifier();
    String functor = act.getFunctor();

    switch (functor) {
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
            break;
    }

    super.executeAction(agName, act);
    logWarnings();
    return u;
}

private void handleMoveTo(String agName, Action act) throws AILexception {
    double x = ((NumberTerm) act.getTerm(0)).solve();
    double y = ((NumberTerm) act.getTerm(1)).solve();

    updateRobotPosition(agName, x, y);
    checkAndAddRubblePercepts(agName, x, y);
    checkAndHandleWarnings(agName, x, y);
}

private void updateRobotPosition(String agName, double x, double y) throws AILexception {
    Predicate oldPos = createAtPredicate(robot_x, robot_y);
    Predicate newPos = createAtPredicate(x, y);

    removePercept(agName, oldPos);
    addPercept(agName, newPos);

    robot_x = x;
    robot_y = y;
}

private void checkAndAddRubblePercepts(String agName, double x, double y) throws AILexception {
    if (isAtPosition(x, y, rubble1_x, rubble1_y) && !robot_rubble1) {
        addRubblePercept(agName, rubble1_x, rubble1_y);
    }
    if (isAtPosition(x, y, rubble2_x, rubble2_y) && !robot_rubble2) {
        addRubblePercept(agName, rubble2_x, rubble2_y);
    }
    if (isAtPosition(x, y, rubble3_x, rubble3_y) && !robot_rubble3) {
        addRubblePercept(agName, rubble3_x, rubble3_y);
    }
}

private void checkAndHandleWarnings(String agName, double x, double y) throws AILexception {
    if (isAtPosition(x, y, siren_x, siren_y)) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    }
    if (isAtPosition(x, y, allclear_x, allclear_y)) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void handleLiftRubble(String agName) throws AILexception {
    if (isAtPosition(robot_x, robot_y, rubble1_x, rubble1_y) && !robot_rubble1) {
        liftRubble(agName, 1);
    } else if (isAtPosition(robot_x, robot_y, rubble2_x, rubble2_y) && !robot_rubble2) {
        liftRubble(agName, 2);
    }
}

private void liftRubble(String agName, int rubbleIndex) throws AILexception {
    double rubbleX = (rubbleIndex == 1) ? rubble1_x : rubble2_x;
    double rubbleY = (rubbleIndex == 1) ? rubble1_y : rubble2_y;

    removePercept(agName, createRubblePredicate(rubbleX, rubbleY));
    addPercept(agName, createHoldingPredicate());
    if (rubbleIndex == 1) {
        robot_rubble1 = true;
    } else {
        robot_rubble2 = true;
    }
}

private void handleDrop(String agName) throws AILexception {
    if (robot_rubble1) {
        dropRubble(agName, 1);
    } else if (robot_rubble2) {
        dropRubble(agName, 2);
    }
}

private void dropRubble(String agName, int rubbleIndex) throws AILexception {
    if (rubbleIndex == 1) {
        robot_rubble1 = false;
        rubble1_x = robot_x;
        rubble1_y = robot_y;
    } else {
        robot_rubble2 = false;
        rubble2_x = robot_x;
        rubble2_y = robot_y;
    }

    removePercept(agName, createHoldingPredicate());
    addPercept(agName, createRubblePredicate(robot_x, robot_y));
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

private void addRubblePercept(String agName, double x, double y) throws AILexception {
    addPercept(agName, createRubblePredicate(x, y));
}

private boolean isAtPosition(double x1, double y1, double x2, double y2) {
    return x1 == x2 && y1 == y2;
}