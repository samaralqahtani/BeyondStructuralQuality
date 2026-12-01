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

    checkAndAddRubblePercepts(agName, x, y);
    checkAndHandleWarnings(agName, x, y);
}

private void handleLiftRubble(String agName) throws AILexception {
    for (int i = 1; i <= 3; i++) {
        if (isAtRubble(robot_x, robot_y, getRubbleX(i), getRubbleY(i), isRobotHoldingRubble(i))) {
            liftRubble(agName, i);
            break;
        }
    }
}

private void handleDrop(String agName) throws AILexception {
    for (int i = 1; i <= 3; i++) {
        if (isRobotHoldingRubble(i)) {
            dropRubble(agName, i);
            break;
        }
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

private void checkAndAddRubblePercepts(String agName, double x, double y) throws AILexception {
    for (int i = 1; i <= 3; i++) {
        checkAndAddRubblePercept(agName, x, y, getRubbleX(i), getRubbleY(i), isRobotHoldingRubble(i));
    }
}

private void checkAndAddRubblePercept(String agName, double x, double y, double rubbleX, double rubbleY, boolean robotRubble) throws AILexception {
    if (isAtRubble(x, y, rubbleX, rubbleY, robotRubble)) {
        Predicate rubble = createRubblePredicate(rubbleX, rubbleY);
        addPercept(agName, rubble);
    }
}

private void checkAndHandleWarnings(String agName, double x, double y) throws AILexception {
    if (x == siren_x && y == siren_y) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    }

    if (x == allclear_x && y == allclear_y) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void liftRubble(String agName, int rubbleIndex) throws AILexception {
    double rubbleX = getRubbleX(rubbleIndex);
    double rubbleY = getRubbleY(rubbleIndex);

    Predicate rubble = createRubblePredicate(rubbleX, rubbleY);
    removePercept(agName, rubble);

    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);

    setRobotRubble(rubbleIndex, true);
}

private void dropRubble(String agName, int rubbleIndex) throws AILexception {
    double rubbleX = robot_x;
    double rubbleY = robot_y;

    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);

    Predicate rubble = createRubblePredicate(rubbleX, rubbleY);
    addPercept(agName, rubble);

    setRubblePosition(rubbleIndex, rubbleX, rubbleY);
    setRobotRubble(rubbleIndex, false);
}

private boolean isAtRubble(double x, double y, double rubbleX, double rubbleY, boolean robotRubble) {
    return x == rubbleX && y == rubbleY && !robotRubble;
}

private double getRubbleX(int rubbleIndex) {
    switch (rubbleIndex) {
        case 1: return rubble1_x;
        case 2: return rubble2_x;
        case 3: return rubble3_x;
        default: throw new IllegalArgumentException("Invalid rubble index");
    }
}

private double getRubbleY(int rubbleIndex) {
    switch (rubbleIndex) {
        case 1: return rubble1_y;
        case 2: return rubble2_y;
        case 3: return rubble3_y;
        default: throw new IllegalArgumentException("Invalid rubble index");
    }
}

private boolean isRobotHoldingRubble(int rubbleIndex) {
    switch (rubbleIndex) {
        case 1: return robot_rubble1;
        case 2: return robot_rubble2;
        case 3: return robot_rubble3;
        default: throw new IllegalArgumentException("Invalid rubble index");
    }
}

private void setRubblePosition(int rubbleIndex, double x, double y) {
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
        default:
            throw new IllegalArgumentException("Invalid rubble index");
    }
}

private void setRobotRubble(int rubbleIndex, boolean value) {
    switch (rubbleIndex) {
        case 1:
            robot_rubble1 = value;
            break;
        case 2:
            robot_rubble2 = value;
            break;
        case 3:
            robot_rubble3 = value;
            break;
        default:
            throw new IllegalArgumentException("Invalid rubble index");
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