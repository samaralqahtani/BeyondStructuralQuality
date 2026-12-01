@Override
public Unifier executeAction(String agName, Action act) throws AILexception {
    executeEnvironmentAction(agName, act);
    super.executeAction(agName, act);
    logWarningMessages();
    return new Unifier();
}

private void executeEnvironmentAction(String agName, Action act) {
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
}

private void moveTo(String agName, Action act) {
    double destinationX = ((NumberTerm) act.getTerm(0)).solve();
    double destinationY = ((NumberTerm) act.getTerm(1)).solve();

    removePercept(agName, coordinatePredicate("at", robot_x, robot_y));
    addPercept(agName, coordinatePredicate("at", destinationX, destinationY));

    robot_x = destinationX;
    robot_y = destinationY;

    revealRubble(agName, rubble1_x, rubble1_y, robot_rubble1);
    revealRubble(agName, rubble2_x, rubble2_y, robot_rubble2);
    revealRubble(agName, rubble3_x, rubble3_y, robot_rubble3);
    updateWarning(agName);
}

private void revealRubble(
        String agName, double rubbleX, double rubbleY, boolean carried) {
    if (carried || !isRobotAt(rubbleX, rubbleY)) {
        return;
    }

    addPercept(agName, coordinatePredicate("rubble", rubbleX, rubbleY));
}

private void updateWarning(String agName) {
    if (isRobotAt(siren_x, siren_y)) {
        addPercept(agName, new Predicate("warning"));
        warning_message = true;
    }

    if (isRobotAt(allclear_x, allclear_y)) {
        removePercept(agName, new Predicate("warning"));
        nowarning_message = true;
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
        String agName,
        double rubbleX,
        double rubbleY,
        boolean alreadyCarried) {
    if (alreadyCarried || robot_y != rubbleY) {
        return alreadyCarried;
    }

    removePercept(agName, coordinatePredicate("rubble", rubbleX, rubbleY));
    addPercept(agName, holdingRubblePredicate());
    return true;
}

private void dropRubble(String agName) {
    if (robot_rubble1) {
        robot_rubble1 = false;
        rubble1_x = robot_x;
        rubble1_y = robot_y;
        addDroppedRubblePercepts(agName, rubble1_x, rubble1_y);
        return;
    }

    if (robot_rubble2) {
        robot_rubble2 = false;
        rubble2_x = robot_x;
        rubble2_y = robot_y;
        addDroppedRubblePercepts(agName, rubble2_x, rubble2_y);
    }
}

private void addDroppedRubblePercepts(
        String agName, double rubbleX, double rubbleY) {
    removePercept(agName, holdingRubblePredicate());
    addPercept(agName, coordinatePredicate("rubble", rubbleX, rubbleY));
}

private boolean isRobotAt(double x, double y) {
    return robot_x == x && robot_y == y;
}

private Predicate coordinatePredicate(String functor, double x, double y) {
    Predicate predicate = new Predicate(functor);
    predicate.addTerm(new NumberTermImpl(x));
    predicate.addTerm(new NumberTermImpl(y));
    return predicate;
}

private Predicate holdingRubblePredicate() {
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    return holding;
}

private void logWarningMessages() {
    warning_message = logIfPending(
            warning_message, "Warning is Sounding");
    nowarning_message = logIfPending(
            nowarning_message, "Warning Ceases");
}

private boolean logIfPending(boolean pending, String message) {
    if (pending) {
        AJPFLogger.info(logname, message);
    }
    return false;
}