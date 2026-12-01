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
    checkAndAddPercepts(agName, x, y);
}

private void updateRobotPosition(String agName, double x, double y) throws AILexception {
    updatePercept(agName, "at", robot_x, robot_y, x, y);
    robot_x = x;
    robot_y = y;
}

private void checkAndAddPercepts(String agName, double x, double y) throws AILexception {
    checkRubblePercepts(agName, x, y);
    checkSpecialLocations(agName, x, y);
}

private void checkRubblePercepts(String agName, double x, double y) throws AILexception {
    checkRubble(agName, x, y, rubble1_x, rubble1_y, robot_rubble1);
    checkRubble(agName, x, y, rubble2_x, rubble2_y, robot_rubble2);
    checkRubble(agName, x, y, rubble3_x, rubble3_y, robot_rubble3);
}

private void checkRubble(String agName, double x, double y, double rubbleX, double rubbleY, boolean robotRubble) throws AILexception {
    if (x == rubbleX && y == rubbleY && !robotRubble) {
        addPercept(agName, createPredicate("rubble", rubbleX, rubbleY));
    }
}

private void checkSpecialLocations(String agName, double x, double y) throws AILexception {
    if (x == siren_x && y == siren_y) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    }

    if (x == allclear_x && y == allclear_y) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void handleLiftRubble(String agName) throws AILexception {
    if (robot_x == rubble1_x && robot_y == rubble1_y && !robot_rubble1) {
        liftRubble(agName, rubble1_x, rubble1_y);
        robot_rubble1 = true;
    } else if (robot_x == rubble2_x && robot_y == rubble2_y && !robot_rubble2) {
        liftRubble(agName, rubble2_x, rubble2_y);
        robot_rubble2 = true;
    }
}

private void liftRubble(String agName, double rubbleX, double rubbleY) throws AILexception {
    removePercept(agName, createPredicate("rubble", rubbleX, rubbleY));
    addPercept(agName, createHoldingPredicate());
}

private void handleDrop(String agName) throws AILexception {
    if (robot_rubble1) {
        dropRubble(agName, 1);
        robot_rubble1 = false;
    } else if (robot_rubble2) {
        dropRubble(agName, 2);
        robot_rubble2 = false;
    }
}

private void dropRubble(String agName, int rubbleIndex) throws AILexception {
    double rubbleX = robot_x;
    double rubbleY = robot_y;

    updateRubblePosition(rubbleIndex, rubbleX, rubbleY);
    removePercept(agName, createHoldingPredicate());
    addPercept(agName, createPredicate("rubble", rubbleX, rubbleY));
}

private void updateRubblePosition(int rubbleIndex, double x, double y) {
    if (rubbleIndex == 1) {
        rubble1_x = x;
        rubble1_y = y;
    } else if (rubbleIndex == 2) {
        rubble2_x = x;
        rubble2_y = y;
    }
}

private void updatePercept(String agName, String predicateName, double oldX, double oldY, double newX, double newY) throws AILexception {
    removePercept(agName, createPredicate(predicateName, oldX, oldY));
    addPercept(agName, createPredicate(predicateName, newX, newY));
}

private Predicate createPredicate(String name, double x, double y) {
    Predicate predicate = new Predicate(name);
    predicate.addTerm(new NumberTermImpl(x));
    predicate.addTerm(new NumberTermImpl(y));
    return predicate;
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