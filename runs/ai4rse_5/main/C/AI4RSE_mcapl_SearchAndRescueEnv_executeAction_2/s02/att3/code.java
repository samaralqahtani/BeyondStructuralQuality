@Override
public Unifier executeAction(String agName, Action act) throws AILexception {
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
    publishPendingMessages();

    return new Unifier();
}

private void moveTo(String agName, Action action) {
    double destinationX = ((NumberTerm) action.getTerm(0)).solve();
    double destinationY = ((NumberTerm) action.getTerm(1)).solve();

    removePercept(agName, coordinatePredicate("at", robot_x, robot_y));

    robot_x = destinationX;
    robot_y = destinationY;

    addPercept(agName, coordinatePredicate("at", robot_x, robot_y));

    revealRubble(agName, rubble1_x, rubble1_y, robot_rubble1);
    revealRubble(agName, rubble2_x, rubble2_y, robot_rubble2);
    revealRubble(agName, rubble3_x, rubble3_y, robot_rubble3);
    updateWarning(agName);
}

private void revealRubble(
        String agName, double rubbleX, double rubbleY, boolean carried) {
    if (!carried && isAt(rubbleX, rubbleY)) {
        addPercept(
                agName,
                coordinatePredicate("rubble", rubbleX, rubbleY));
    }
}

private void updateWarning(String agName) {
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
    } else if (robot_x == rubble2_x) {
        robot_rubble2 = liftRubbleAt(
                agName, rubble2_x, rubble2_y, robot_rubble2);
    }
}

private boolean liftRubbleAt(
        String agName, double rubbleX, double rubbleY, boolean carried) {
    if (carried || !isAt(rubbleX, rubbleY)) {
        return carried;
    }

    removePercept(
            agName,
            coordinatePredicate("rubble", rubbleX, rubbleY));
    addPercept(agName, holdingRubblePredicate());
    return true;
}

private void dropRubble(String agName) {
    if (robot_rubble1) {
        robot_rubble1 = false;
        rubble1_x = robot_x;
        rubble1_y = robot_y;
        addDroppedRubblePercepts(agName, rubble1_x, rubble1_y);
    } else if (robot_rubble2) {
        robot_rubble2 = false;
        rubble2_x = robot_x;
        rubble2_y = robot_y;
        addDroppedRubblePercepts(agName, rubble2_x, rubble2_y);
    }
}

private void addDroppedRubblePercepts(
        String agName, double rubbleX, double rubbleY) {
    removePercept(agName, holdingRubblePredicate());
    addPercept(
            agName,
            coordinatePredicate("rubble", rubbleX, rubbleY));
}

private boolean isAt(double x, double y) {
    return robot_x == x && robot_y == y;
}

private Predicate coordinatePredicate(
        String functor, double x, double y) {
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

private void publishPendingMessages() {
    if (warning_message) {
        AJPFLogger.info(logname, "Warning is Sounding");
        warning_message = false;
    }

    if (nowarning_message) {
        AJPFLogger.info(logname, "Warning Ceases");
        nowarning_message = false;
    }
}