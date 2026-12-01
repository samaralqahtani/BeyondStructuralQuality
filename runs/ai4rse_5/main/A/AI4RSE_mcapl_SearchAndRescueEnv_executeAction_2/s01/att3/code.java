@Override
public Unifier executeAction(String agName, Action act) throws AILexception {
    performAction(agName, act);
    super.executeAction(agName, act);
    publishPendingMessages();
    return new Unifier();
}

private void performAction(String agName, Action act) {
    switch (act.getFunctor()) {
        case "move_to":
            moveTo(agName, act);
            return;
        case "lift_rubble":
            liftRubble(agName);
            return;
        case "drop":
            dropRubble(agName);
            return;
        default:
            return;
    }
}

private void moveTo(String agName, Action act) {
    double destinationX = solve(act, 0);
    double destinationY = solve(act, 1);

    removePercept(agName, createLocatedPredicate("at", robot_x, robot_y));

    robot_x = destinationX;
    robot_y = destinationY;

    addPercept(agName, createLocatedPredicate("at", robot_x, robot_y));

    revealRubble(agName, rubble1_x, rubble1_y, robot_rubble1);
    revealRubble(agName, rubble2_x, rubble2_y, robot_rubble2);
    revealRubble(agName, rubble3_x, rubble3_y, robot_rubble3);

    activateWarningIfRequired(agName);
    clearWarningIfRequired(agName);
}

private double solve(Action act, int termIndex) {
    return ((NumberTerm) act.getTerm(termIndex)).solve();
}

private void revealRubble(
        String agName, double rubbleX, double rubbleY, boolean carried) {
    if (carried || !isRobotAt(rubbleX, rubbleY)) {
        return;
    }

    addPercept(
        agName,
        createLocatedPredicate("rubble", rubbleX, rubbleY)
    );
}

private void activateWarningIfRequired(String agName) {
    if (!isRobotAt(siren_x, siren_y)) {
        return;
    }

    warning_message = true;
    addPercept(agName, new Predicate("warning"));
}

private void clearWarningIfRequired(String agName) {
    if (!isRobotAt(allclear_x, allclear_y)) {
        return;
    }

    nowarning_message = true;
    removePercept(agName, new Predicate("warning"));
}

private void liftRubble(String agName) {
    if (robot_x == rubble1_x) {
        robot_rubble1 = liftIfAvailable(
            agName, rubble1_x, rubble1_y, robot_rubble1
        );
        return;
    }

    if (robot_x == rubble2_x) {
        robot_rubble2 = liftIfAvailable(
            agName, rubble2_x, rubble2_y, robot_rubble2
        );
    }
}

private boolean liftIfAvailable(
        String agName, double rubbleX, double rubbleY, boolean carried) {
    if (carried || !isRobotAt(rubbleX, rubbleY)) {
        return carried;
    }

    removePercept(
        agName,
        createLocatedPredicate("rubble", rubbleX, rubbleY)
    );
    addPercept(agName, createHoldingRubblePredicate());
    return true;
}

private void dropRubble(String agName) {
    if (robot_rubble1) {
        dropRubbleOne(agName);
        return;
    }

    if (robot_rubble2) {
        dropRubbleTwo(agName);
    }
}

private void dropRubbleOne(String agName) {
    robot_rubble1 = false;
    rubble1_x = robot_x;
    rubble1_y = robot_y;
    updatePerceptsAfterDrop(agName, rubble1_x, rubble1_y);
}

private void dropRubbleTwo(String agName) {
    robot_rubble2 = false;
    rubble2_x = robot_x;
    rubble2_y = robot_y;
    updatePerceptsAfterDrop(agName, rubble2_x, rubble2_y);
}

private void updatePerceptsAfterDrop(
        String agName, double rubbleX, double rubbleY) {
    removePercept(agName, createHoldingRubblePredicate());
    addPercept(
        agName,
        createLocatedPredicate("rubble", rubbleX, rubbleY)
    );
}

private void publishPendingMessages() {
    warning_message = logAndReset(
        warning_message,
        "Warning is Sounding"
    );
    nowarning_message = logAndReset(
        nowarning_message,
        "Warning Ceases"
    );
}

private boolean logAndReset(boolean pending, String message) {
    if (pending) {
        AJPFLogger.info(logname, message);
    }
    return false;
}

private boolean isRobotAt(double x, double y) {
    return robot_x == x && robot_y == y;
}

private Predicate createLocatedPredicate(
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