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
    checkAndHandleWarnings(agName, x, y);
}

private void updateRobotPosition(String agName, double x, double y) {
    Predicate oldPos = createAtPredicate(robot_x, robot_y);
    Predicate newPos = createAtPredicate(x, y);

    removePercept(agName, oldPos);
    addPercept(agName, newPos);

    robot_x = x;
    robot_y = y;
}

private void checkAndAddRubblePercepts(String agName, double x, double y) {
    checkAndAddRubble(agName, x, y, rubble1_x, rubble1_y, robot_rubble1);
    checkAndAddRubble(agName, x, y, rubble2_x, rubble2_y, robot_rubble2);
    checkAndAddRubble(agName, x, y, rubble3_x, rubble3_y, robot_rubble3);
}

private void checkAndAddRubble(String agName, double x, double y, double rubbleX, double rubbleY, boolean robotRubble) {
    if (x == rubbleX && y == rubbleY && !robotRubble) {
        Predicate rubble = createRubblePredicate(rubbleX, rubbleY);
        addPercept(agName, rubble);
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
    if (robot_x == rubble1_x && robot_y == rubble1_y && !robot_rubble1) {
        liftRubble(agName, rubble1_x, rubble1_y);
        robot_rubble1 = true;
    } else if (robot_x == rubble2_x && robot_y == rubble2_y && !robot_rubble2) {
        liftRubble(agName, rubble2_x, rubble2_y);
        robot_rubble2 = true;
    }
}

private void liftRubble(String agName, double rubbleX, double rubbleY) {
    Predicate rubble = createRubblePredicate(rubbleX, rubbleY);
    removePercept(agName, rubble);

    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
}

private void handleDrop(String agName) {
    if (robot_rubble1) {
        dropRubble(agName, rubble1_x, rubble1_y);
        robot_rubble1 = false;
    } else if (robot_rubble2) {
        dropRubble(agName, rubble2_x, rubble2_y);
        robot_rubble2 = false;
    }
}

private void dropRubble(String agName, double rubbleX, double rubbleY) {
    rubbleX = robot_x;
    rubbleY = robot_y;

    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);

    Predicate rubble = createRubblePredicate(rubbleX, rubbleY);
    addPercept(agName, rubble);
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