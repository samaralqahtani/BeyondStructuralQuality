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
    handleRubbleDetection(agName, x, y);
    handleWarnings(agName, x, y);
}

private void updateRobotPosition(String agName, double x, double y) throws AILexception {
    updatePercept(agName, createAtPredicate(robot_x, robot_y), createAtPredicate(x, y));
    robot_x = x;
    robot_y = y;
}

private void handleRubbleDetection(String agName, double x, double y) throws AILexception {
    checkAndAddRubblePercept(agName, x, y, rubble1_x, rubble1_y, !robot_rubble1);
    checkAndAddRubblePercept(agName, x, y, rubble2_x, rubble2_y, !robot_rubble2);
    checkAndAddRubblePercept(agName, x, y, rubble3_x, rubble3_y, !robot_rubble3);
}

private void handleWarnings(String agName, double x, double y) throws AILexception {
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
    if (tryLiftRubble(agName, rubble1_x, rubble1_y, !robot_rubble1, () -> robot_rubble1 = true)) return;
    if (tryLiftRubble(agName, rubble2_x, rubble2_y, !robot_rubble2, () -> robot_rubble2 = true)) return;
}

private boolean tryLiftRubble(String agName, double rubbleX, double rubbleY, boolean canLift, Runnable onLift) throws AILexception {
    if (isAtPosition(robot_x, robot_y, rubbleX, rubbleY) && canLift) {
        updatePercept(agName, createRubblePredicate(rubbleX, rubbleY), createHoldingPredicate());
        onLift.run();
        return true;
    }
    return false;
}

private void handleDrop(String agName) throws AILexception {
    if (tryDropRubble(agName, robot_rubble1, () -> {
        robot_rubble1 = false;
        rubble1_x = robot_x;
        rubble1_y = robot_y;
    })) return;

    if (tryDropRubble(agName, robot_rubble2, () -> {
        robot_rubble2 = false;
        rubble2_x = robot_x;
        rubble2_y = robot_y;
    })) return;
}

private boolean tryDropRubble(String agName, boolean isHolding, Runnable onDrop) throws AILexception {
    if (isHolding) {
        onDrop.run();
        updatePercept(agName, createHoldingPredicate(), createRubblePredicate(robot_x, robot_y));
        return true;
    }
    return false;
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

private void checkAndAddRubblePercept(String agName, double x, double y, double rubbleX, double rubbleY, boolean canDetect) throws AILexception {
    if (isAtPosition(x, y, rubbleX, rubbleY) && canDetect) {
        addPercept(agName, createRubblePredicate(rubbleX, rubbleY));
    }
}

private Predicate createAtPredicate(double x, double y) {
    return createPredicate("at", x, y);
}

private Predicate createRubblePredicate(double x, double y) {
    return createPredicate("rubble", x, y);
}

private Predicate createHoldingPredicate() {
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    return holding;
}

private Predicate createPredicate(String name, double x, double y) {
    Predicate predicate = new Predicate(name);
    predicate.addTerm(new NumberTermImpl(x));
    predicate.addTerm(new NumberTermImpl(y));
    return predicate;
}

private boolean isAtPosition(double x1, double y1, double x2, double y2) {
    return Double.compare(x1, x2) == 0 && Double.compare(y1, y2) == 0;
}