@Override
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

    warning_message = logIfPending(
            warning_message, "Warning is Sounding");
    nowarning_message = logIfPending(
            nowarning_message, "Warning Ceases");

    return unifier;
}

private void moveTo(String agName, Action act) {
    double x = ((NumberTerm) act.getTerm(0)).solve();
    double y = ((NumberTerm) act.getTerm(1)).solve();

    removePercept(agName, createCoordinatePredicate(
            "at", robot_x, robot_y));
    addPercept(agName, createCoordinatePredicate("at", x, y));

    robot_x = x;
    robot_y = y;

    revealRubble(agName, rubble1_x, rubble1_y, robot_rubble1);
    revealRubble(agName, rubble2_x, rubble2_y, robot_rubble2);
    revealRubble(agName, rubble3_x, rubble3_y, robot_rubble3);
    updateWarningPercept(agName);
}

private void revealRubble(
        String agName, double x, double y, boolean held) {
    if (isAvailableAt(x, y, held)) {
        addPercept(agName, createCoordinatePredicate("rubble", x, y));
    }
}

private void updateWarningPercept(String agName) {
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
        robot_rubble1 = liftRubbleAt(
                agName, rubble1_x, rubble1_y, robot_rubble1);
        return;
    }

    if (robot_x == rubble2_x) {
        robot_rubble2 = liftRubbleAt(
                agName, rubble2_x, rubble2_y, robot_rubble2);
    }
}

private boolean liftRubbleAt(
        String agName, double x, double y, boolean held) {
    if (isAvailableAt(x, y, held)) {
        removePercept(
                agName, createCoordinatePredicate("rubble", x, y));
        addPercept(agName, createHoldingRubblePredicate());
        return true;
    }

    return held;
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
        String agName, double x, double y) {
    removePercept(agName, createHoldingRubblePredicate());
    addPercept(
            agName, createCoordinatePredicate("rubble", x, y));
}

private boolean isAvailableAt(double x, double y, boolean held) {
    return Boolean.logicalAnd(!held, isAt(x, y));
}

private boolean isAt(double x, double y) {
    return Boolean.logicalAnd(robot_x == x, robot_y == y);
}

private Predicate createCoordinatePredicate(
        String functor, double x, double y) {
    Predicate predicate = new Predicate(functor);
    predicate.addTerm(new NumberTermImpl(x));
    predicate.addTerm(new NumberTermImpl(y));
    return predicate;
}

private Predicate createHoldingRubblePredicate() {
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    return holding;
}

private boolean logIfPending(boolean pending, String message) {
    if (pending) {
        AJPFLogger.info(logname, message);
    }
    return false;
}