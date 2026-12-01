public Unifier executeAction(String agName, Action act) throws AILexception {
    Unifier unifier = new Unifier();

    switch (act.getFunctor()) {
        case "move_to":
            moveTo(agName, act);
            break;
        case "lift_rubble":
            liftRubble(agName);
            break;
        case "drop":
            dropRubble(agName);
            break;
        default:
            break;
    }

    super.executeAction(agName, act);
    logWarningState();

    return unifier;
}

private void moveTo(String agName, Action act) {
    double x = ((NumberTerm) act.getTerm(0)).solve();
    double y = ((NumberTerm) act.getTerm(1)).solve();

    removePercept(agName, createPositionPredicate(robot_x, robot_y));
    addPercept(agName, createPositionPredicate(x, y));

    robot_x = x;
    robot_y = y;

    addRubblePerceptIfPresent(
            agName, rubble1_x, rubble1_y, robot_rubble1);
    addRubblePerceptIfPresent(
            agName, rubble2_x, rubble2_y, robot_rubble2);
    addRubblePerceptIfPresent(
            agName, rubble3_x, rubble3_y, robot_rubble3);

    updateWarningState(agName);
}

private void addRubblePerceptIfPresent(
        String agName, double rubbleX, double rubbleY, boolean isHeld) {
    if (!isHeld && isAt(rubbleX, rubbleY)) {
        addPercept(agName, createRubblePredicate(rubbleX, rubbleY));
    }
}

private void updateWarningState(String agName) {
    if (isAt(siren_x, siren_y)) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    }

    if (isAt(allclear_x, allclear_y)) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void liftRubble(String agName) {
    if (robot_x == rubble1_x) {
        if (robot_y == rubble1_y && !robot_rubble1) {
            removePercept(
                    agName, createRubblePredicate(rubble1_x, rubble1_y));
            addPercept(agName, createHoldingRubblePredicate());
            robot_rubble1 = true;
        }
    } else if (robot_x == rubble2_x
            && robot_y == rubble2_y
            && !robot_rubble2) {
        removePercept(
                agName, createRubblePredicate(rubble2_x, rubble2_y));
        addPercept(agName, createHoldingRubblePredicate());
        robot_rubble2 = true;
    }
}

private void dropRubble(String agName) {
    if (robot_rubble1) {
        robot_rubble1 = false;
        rubble1_x = robot_x;
        rubble1_y = robot_y;
        updatePerceptsAfterDrop(agName, rubble1_x, rubble1_y);
    } else if (robot_rubble2) {
        robot_rubble2 = false;
        rubble2_x = robot_x;
        rubble2_y = robot_y;
        updatePerceptsAfterDrop(agName, rubble2_x, rubble2_y);
    }
}

private void updatePerceptsAfterDrop(
        String agName, double rubbleX, double rubbleY) {
    removePercept(agName, createHoldingRubblePredicate());
    addPercept(agName, createRubblePredicate(rubbleX, rubbleY));
}

private boolean isAt(double x, double y) {
    return robot_x == x && robot_y == y;
}

private Predicate createPositionPredicate(double x, double y) {
    Predicate position = new Predicate("at");
    position.addTerm(new NumberTermImpl(x));
    position.addTerm(new NumberTermImpl(y));
    return position;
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

private void logWarningState() {
    if (warning_message) {
        AJPFLogger.info(logname, "Warning is Sounding");
        warning_message = false;
    }

    if (nowarning_message) {
        AJPFLogger.info(logname, "Warning Ceases");
        nowarning_message = false;
    }
}