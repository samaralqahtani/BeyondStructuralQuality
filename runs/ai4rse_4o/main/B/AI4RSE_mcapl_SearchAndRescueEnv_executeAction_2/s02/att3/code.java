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
    processRubblePercepts(agName, x, y);
    processWarningPercepts(agName, x, y);
}

private void updateRobotPosition(String agName, double x, double y) throws AILexception {
    updatePercept(agName, createAtPredicate(robot_x, robot_y), createAtPredicate(x, y));
    robot_x = x;
    robot_y = y;
}

private void processRubblePercepts(String agName, double x, double y) throws AILexception {
    checkAndAddRubblePercept(agName, x, y, rubble1_x, rubble1_y, robot_rubble1);
    checkAndAddRubblePercept(agName, x, y, rubble2_x, rubble2_y, robot_rubble2);
    checkAndAddRubblePercept(agName, x, y, rubble3_x, rubble3_y, robot_rubble3);
}

private void checkAndAddRubblePercept(String agName, double x, double y, double rubbleX, double rubbleY, boolean robotRubble) throws AILexception {
    if (x == rubbleX && y == rubbleY && !robotRubble) {
        addPercept(agName, createRubblePredicate(rubbleX, rubbleY));
    }
}

private void processWarningPercepts(String agName, double x, double y) throws AILexception {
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
        liftRubble(agName, 1);
    } else if (robot_x == rubble2_x && robot_y == rubble2_y && !robot_rubble2) {
        liftRubble(agName, 2);
    }
}

private void liftRubble(String agName, int rubbleIndex) throws AILexception {
    double rubbleX = getRubbleX(rubbleIndex);
    double rubbleY = getRubbleY(rubbleIndex);

    updatePercept(agName, createRubblePredicate(rubbleX, rubbleY), createHoldingPredicate());
    setRobotRubble(rubbleIndex, true);
}

private void handleDrop(String agName) throws AILexception {
    if (robot_rubble1) {
        dropRubble(agName, 1);
    } else if (robot_rubble2) {
        dropRubble(agName, 2);
    }
}

private void dropRubble(String agName, int rubbleIndex) throws AILexception {
    boolean isRubble1 = rubbleIndex == 1;
    if (isRubble1) {
        robot_rubble1 = false;
        rubble1_x = robot_x;
        rubble1_y = robot_y;
    } else {
        robot_rubble2 = false;
        rubble2_x = robot_x;
        rubble2_y = robot_y;
    }

    updatePercept(agName, createHoldingPredicate(), createRubblePredicate(
        isRubble1 ? rubble1_x : rubble2_x,
        isRubble1 ? rubble1_y : rubble2_y
    ));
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

private void updatePercept(String agName, Predicate oldPercept, Predicate newPercept) throws AILexception {
    removePercept(agName, oldPercept);
    addPercept(agName, newPercept);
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

private double getRubbleX(int rubbleIndex) {
    return rubbleIndex == 1 ? rubble1_x : rubble2_x;
}

private double getRubbleY(int rubbleIndex) {
    return rubbleIndex == 1 ? rubble1_y : rubble2_y;
}

private void setRobotRubble(int rubbleIndex, boolean value) {
    if (rubbleIndex == 1) {
        robot_rubble1 = value;
    } else {
        robot_rubble2 = value;
    }
}