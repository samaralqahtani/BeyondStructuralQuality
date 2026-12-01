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
    logWarningMessages();

    return result;
}

private void moveTo(String agName, Action act) {
    double x = ((NumberTerm) act.getTerm(0)).solve();
    double y = ((NumberTerm) act.getTerm(1)).solve();

    removePercept(agName, locationPredicate("at", robot_x, robot_y));
    addPercept(agName, locationPredicate("at", x, y));

    robot_x = x;
    robot_y = y;

    addRubblePerceptIfPresent(
        agName, rubble1_x, rubble1_y, robot_rubble1);
    addRubblePerceptIfPresent(
        agName, rubble2_x, rubble2_y, robot_rubble2);
    addRubblePerceptIfPresent(
        agName, rubble3_x, rubble3_y, robot_rubble3);

    updateWarningPercept(agName);
}

private void addRubblePerceptIfPresent(
        String agName, double rubbleX, double rubbleY, boolean carried) {
    if (!carried && isRobotAt(rubbleX, rubbleY)) {
        addPercept(agName, locationPredicate("rubble", rubbleX, rubbleY));
    }
}

private void updateWarningPercept(String agName) {
    if (isRobotAt(siren_x, siren_y)) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    }

    if (isRobotAt(allclear_x, allclear_y)) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void liftRubble(String agName) {
    if (robot_x == rubble1_x) {
        if (robot_y == rubble1_y && !robot_rubble1) {
            removePercept(
                agName, locationPredicate("rubble", rubble1_x, rubble1_y));
            addPercept(agName, holdingRubblePredicate());
            robot_rubble1 = true;
        }
    } else if (robot_x == rubble2_x
            && robot_y == rubble2_y
            && !robot_rubble2) {
        removePercept(
            agName, locationPredicate("rubble", rubble2_x, rubble2_y));
        addPercept(agName, holdingRubblePredicate());
        robot_rubble2 = true;
    }
}

private void dropRubble(String agName) {
    if (robot_rubble1) {
        robot_rubble1 = false;
        rubble1_x = robot_x;
        rubble1_y = robot_y;
        updateDroppedRubblePercepts(agName, rubble1_x, rubble1_y);
    } else if (robot_rubble2) {
        robot_rubble2 = false;
        rubble2_x = robot_x;
        rubble2_y = robot_y;
        updateDroppedRubblePercepts(agName, rubble2_x, rubble2_y);
    }
}

private void updateDroppedRubblePercepts(
        String agName, double rubbleX, double rubbleY) {
    removePercept(agName, holdingRubblePredicate());
    addPercept(agName, locationPredicate("rubble", rubbleX, rubbleY));
}

private boolean isRobotAt(double x, double y) {
    return robot_x == x && robot_y == y;
}

private Predicate locationPredicate(String functor, double x, double y) {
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
    if (warning_message) {
        AJPFLogger.info(logname, "Warning is Sounding");
        warning_message = false;
    }

    if (nowarning_message) {
        AJPFLogger.info(logname, "Warning Ceases");
        nowarning_message = false;
    }
}