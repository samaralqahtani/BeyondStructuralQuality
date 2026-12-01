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

    updatePosition(agName, x, y);
    checkAndHandleRubble(agName, x, y);
    checkAndHandleWarnings(agName, x, y);
}

private void updatePosition(String agName, double x, double y) {
    updatePercept(agName, "at", robot_x, robot_y, x, y);
    robot_x = x;
    robot_y = y;
}

private void checkAndHandleRubble(String agName, double x, double y) {
    checkAndAddRubble(agName, x, y, rubble1_x, rubble1_y, robot_rubble1);
    checkAndAddRubble(agName, x, y, rubble2_x, rubble2_y, robot_rubble2);
    checkAndAddRubble(agName, x, y, rubble3_x, rubble3_y, robot_rubble3);
}

private void checkAndAddRubble(String agName, double x, double y, double rubbleX, double rubbleY, boolean robotRubble) {
    if (x == rubbleX && y == rubbleY && !robotRubble) {
        addPercept(agName, createPredicate("rubble", rubbleX, rubbleY));
    }
}

private void checkAndHandleWarnings(String agName, double x, double y) {
    if (x == siren_x && y == siren_y) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    } else if (x == allclear_x && y == allclear_y) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void handleLiftRubble(String agName) {
    if (canLiftRubble(robot_x, robot_y, rubble1_x, rubble1_y, robot_rubble1)) {
        liftRubble(agName, rubble1_x, rubble1_y);
        robot_rubble1 = true;
    } else if (canLiftRubble(robot_x, robot_y, rubble2_x, rubble2_y, robot_rubble2)) {
        liftRubble(agName, rubble2_x, rubble2_y);
        robot_rubble2 = true;
    }
}

private boolean canLiftRubble(double robotX, double robotY, double rubbleX, double rubbleY, boolean robotRubble) {
    return robotX == rubbleX && robotY == rubbleY && !robotRubble;
}

private void liftRubble(String agName, double rubbleX, double rubbleY) {
    removePercept(agName, createPredicate("rubble", rubbleX, rubbleY));
    addPercept(agName, createHoldingPredicate());
}

private void handleDrop(String agName) {
    if (robot_rubble1) {
        dropRubble(agName, 1);
    } else if (robot_rubble2) {
        dropRubble(agName, 2);
    }
}

private void dropRubble(String agName, int rubbleIndex) {
    double[] rubbleCoords = updateRubbleCoordinates(rubbleIndex);
    removePercept(agName, createHoldingPredicate());
    addPercept(agName, createPredicate("rubble", rubbleCoords[0], rubbleCoords[1]));
}

private double[] updateRubbleCoordinates(int rubbleIndex) {
    double[] coords = new double[2];
    coords[0] = robot_x;
    coords[1] = robot_y;

    if (rubbleIndex == 1) {
        robot_rubble1 = false;
        rubble1_x = coords[0];
        rubble1_y = coords[1];
    } else if (rubbleIndex == 2) {
        robot_rubble2 = false;
        rubble2_x = coords[0];
        rubble2_y = coords[1];
    }

    return coords;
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

private void updatePercept(String agName, String predicateName, double oldX, double oldY, double newX, double newY) {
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