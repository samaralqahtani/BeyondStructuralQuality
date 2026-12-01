@Override
public Unifier executeAction(String agName, Action act) throws AILexception {
    Unifier result = new Unifier();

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
    logPendingWarningMessages();
    return result;
}

private void moveTo(String agName, Action act) {
    double destinationX = ((NumberTerm) act.getTerm(0)).solve();
    double destinationY = ((NumberTerm) act.getTerm(1)).solve();

    removePercept(agName, positionPredicate("at", robot_x, robot_y));
    addPercept(agName, positionPredicate("at", destinationX, destinationY));

    robot_x = destinationX;
    robot_y = destinationY;

    revealRubble(agName, rubble1_x, rubble1_y, robot_rubble1);
    revealRubble(agName, rubble2_x, rubble2_y, robot_rubble2);
    revealRubble(agName, rubble3_x, rubble3_y, robot_rubble3);
    updateWarningPercept(agName);
}

private void revealRubble(
        String agName, double rubbleX, double rubbleY, boolean carried) {
    if (!carried && isRobotAt(rubbleX, rubbleY)) {
        addPercept(agName, positionPredicate("rubble", rubbleX, rubbleY));
    }
}

private void updateWarningPercept(String agName) {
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
        liftRubbleAt(
                agName,
                rubble1_x,
                rubble1_y,
                robot_rubble1,
                () -> robot_rubble1 = true);
        return;
    }

    if (robot_x == rubble2_x) {
        liftRubbleAt(
                agName,
                rubble2_x,
                rubble2_y,
                robot_rubble2,
                () -> robot_rubble2 = true);
    }
}

private void liftRubbleAt(
        String agName,
        double rubbleX,
        double rubbleY,
        boolean carried,
        Runnable markAsCarried) {
    if (robot_y != rubbleY || carried) {
        return;
    }

    removePercept(agName, positionPredicate("rubble", rubbleX, rubbleY));
    addPercept(agName, holdingRubblePredicate());
    markAsCarried.run();
}

private void dropRubble(String agName) {
    if (robot_rubble1) {
        robot_rubble1 = false;
        rubble1_x = robot_x;
        rubble1_y = robot_y;
        updateDroppedRubblePercepts(agName, rubble1_x, rubble1_y);
        return;
    }

    if (robot_rubble2) {
        robot_rubble2 = false;
        rubble2_x = robot_x;
        rubble2_y = robot_y;
        updateDroppedRubblePercepts(agName, rubble2_x, rubble2_y);
    }
}

private void updateDroppedRubblePercepts(
        String agName, double rubbleX, double rubbleY) {
    removePercept(agName, holdingRubblePredicate());
    addPercept(agName, positionPredicate("rubble", rubbleX, rubbleY));
}

private boolean isRobotAt(double x, double y) {
    return robot_x == x && robot_y == y;
}

private Predicate positionPredicate(String functor, double x, double y) {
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

private void logPendingWarningMessages() {
    if (warning_message) {
        AJPFLogger.info(logname, "Warning is Sounding");
        warning_message = false;
    }

    if (nowarning_message) {
        AJPFLogger.info(logname, "Warning Ceases");
        nowarning_message = false;
    }
}