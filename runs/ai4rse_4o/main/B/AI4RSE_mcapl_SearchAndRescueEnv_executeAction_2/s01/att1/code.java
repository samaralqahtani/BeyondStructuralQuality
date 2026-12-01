public Unifier executeAction(String agName, Action act) throws AILexception {
    Unifier u = new Unifier();
    String action = act.getFunctor();

    switch (action) {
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

    checkAndAddRubblePercept(agName, x, y, rubble1_x, rubble1_y, robot_rubble1);
    checkAndAddRubblePercept(agName, x, y, rubble2_x, rubble2_y, robot_rubble2);
    checkAndAddRubblePercept(agName, x, y, rubble3_x, rubble3_y, robot_rubble3);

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

private void handleDrop(String agName) throws AILexception {
    if (robot_rubble1) {
        dropRubble(agName, 1);
        robot_rubble1 = false;
    } else if (robot_rubble2) {
        dropRubble(agName, 2);
        robot_rubble2 = false;
    }
}

private void updateRobotPosition(String agName, double x, double y) throws AILexception {
    Predicate oldPos = createAtPredicate(robot_x, robot_y);
    Predicate newPos = createAtPredicate(x, y);

    removePercept(agName, oldPos);
    addPercept(agName, newPos);

    robot_x = x;
    robot_y = y;
}

private void checkAndAddRubblePercept(String agName, double x, double y, double rubbleX, double rubbleY, boolean robotRubble) throws AILexception {
    if (x == rubbleX && y == rubbleY && !robotRubble) {
        Predicate rubble = createRubblePredicate(rubbleX, rubbleY);
        addPercept(agName, rubble);
    }
}

private void liftRubble(String agName, double rubbleX, double rubbleY) throws AILexception {
    Predicate rubble = createRubblePredicate(rubbleX, rubbleY);
    removePercept(agName, rubble);

    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
}

private void dropRubble(String agName, int rubbleIndex) throws AILexception {
    double rubbleX = (rubbleIndex == 1) ? rubble1_x : rubble2_x;
    double rubbleY = (rubbleIndex == 1) ? rubble1_y : rubble2_y;

    rubbleX = robot_x;
    rubbleY = robot_y;

    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);

    Predicate rubble = createRubblePredicate(rubbleX, rubbleY);
    addPercept(agName, rubble);

    if (rubbleIndex == 1) {
        rubble1_x = rubbleX;
        rubble1_y = rubbleY;
    } else {
        rubble2_x = rubbleX;
        rubble2_y = rubbleY;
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