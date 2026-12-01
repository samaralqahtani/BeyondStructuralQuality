public Unifier executeAction(String agName, Action act) throws AILexception {
    String functor = act.getFunctor();

    if ("move_to".equals(functor)) {
        moveTo(agName, act);
    } else if ("lift_rubble".equals(functor)) {
        liftRubble(agName);
    } else if ("drop".equals(functor)) {
        dropRubble(agName);
    }

    super.executeAction(agName, act);
    logWarningMessages();

    return new Unifier();
}

private void moveTo(String agName, Action act) {
    double x = ((NumberTerm) act.getTerm(0)).solve();
    double y = ((NumberTerm) act.getTerm(1)).solve();

    removePercept(agName, createPositionPredicate("at", robot_x, robot_y));
    addPercept(agName, createPositionPredicate("at", x, y));

    robot_x = x;
    robot_y = y;

    revealRubble(agName, rubble1_x, rubble1_y, robot_rubble1);
    revealRubble(agName, rubble2_x, rubble2_y, robot_rubble2);
    revealRubble(agName, rubble3_x, rubble3_y, robot_rubble3);
    updateWarning(agName);
}

private void revealRubble(
        String agName, double rubbleX, double rubbleY, boolean carried) {
    if (!carried && isRobotAt(rubbleX, rubbleY)) {
        addPercept(
                agName,
                createPositionPredicate("rubble", rubbleX, rubbleY));
    }
}

private void updateWarning(String agName) {
    Predicate warning = new Predicate("warning");

    if (isRobotAt(siren_x, siren_y)) {
        warning_message = true;
        addPercept(agName, warning);
    }

    if (isRobotAt(allclear_x, allclear_y)) {
        nowarning_message = true;
        removePercept(agName, warning);
    }
}

private void liftRubble(String agName) {
    if (robot_x == rubble1_x) {
        if (!robot_rubble1 && robot_y == rubble1_y) {
            removePercept(
                    agName,
                    createPositionPredicate("rubble", rubble1_x, rubble1_y));
            addPercept(agName, createHoldingRubblePredicate());
            robot_rubble1 = true;
        }
        return;
    }

    if (robot_x == rubble2_x
            && robot_y == rubble2_y
            && !robot_rubble2) {
        removePercept(
                agName,
                createPositionPredicate("rubble", rubble2_x, rubble2_y));
        addPercept(agName, createHoldingRubblePredicate());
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
    removePercept(agName, createHoldingRubblePredicate());
    addPercept(
            agName,
            createPositionPredicate("rubble", rubbleX, rubbleY));
}

private boolean isRobotAt(double x, double y) {
    return robot_x == x && robot_y == y;
}

private Predicate createPositionPredicate(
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