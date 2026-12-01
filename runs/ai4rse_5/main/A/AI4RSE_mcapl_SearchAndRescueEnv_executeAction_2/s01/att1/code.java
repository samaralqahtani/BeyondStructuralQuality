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
    double newX = ((NumberTerm) act.getTerm(0)).solve();
    double newY = ((NumberTerm) act.getTerm(1)).solve();

    removePercept(agName, createLocationPredicate("at", robot_x, robot_y));
    addPercept(agName, createLocationPredicate("at", newX, newY));

    robot_x = newX;
    robot_y = newY;

    addRubblePerceptIfPresent(
        agName, rubble1_x, rubble1_y, robot_rubble1
    );
    addRubblePerceptIfPresent(
        agName, rubble2_x, rubble2_y, robot_rubble2
    );
    addRubblePerceptIfPresent(
        agName, rubble3_x, rubble3_y, robot_rubble3
    );

    updateWarningPercept(agName);
}

private void addRubblePerceptIfPresent(
        String agName, double rubbleX, double rubbleY, boolean carryingRubble) {
    if (isRobotAt(rubbleX, rubbleY) && !carryingRubble) {
        addPercept(
            agName,
            createLocationPredicate("rubble", rubbleX, rubbleY)
        );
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
            removeRubbleAndStartHolding(agName, rubble1_x, rubble1_y);
            robot_rubble1 = true;
        }
        return;
    }

    if (robot_x == rubble2_x
            && robot_y == rubble2_y
            && !robot_rubble2) {
        removeRubbleAndStartHolding(agName, rubble2_x, rubble2_y);
        robot_rubble2 = true;
    }
}

private void removeRubbleAndStartHolding(
        String agName, double rubbleX, double rubbleY) {
    removePercept(
        agName,
        createLocationPredicate("rubble", rubbleX, rubbleY)
    );
    addPercept(agName, createHoldingRubblePredicate());
}

private void dropRubble(String agName) {
    if (robot_rubble1) {
        robot_rubble1 = false;
        rubble1_x = robot_x;
        rubble1_y = robot_y;
        updatePerceptsAfterDrop(agName, rubble1_x, rubble1_y);
        return;
    }

    if (robot_rubble2) {
        robot_rubble2 = false;
        rubble2_x = robot_x;
        rubble2_y = robot_y;
        updatePerceptsAfterDrop(agName, rubble2_x, rubble2_y);
    }
}

private void updatePerceptsAfterDrop(
        String agName, double rubbleX, double rubbleY) {
    removePercept(agName, createHoldingRubblePredicate());
    addPercept(
        agName,
        createLocationPredicate("rubble", rubbleX, rubbleY)
    );
}

private boolean isRobotAt(double x, double y) {
    return robot_x == x && robot_y == y;
}

private Predicate createLocationPredicate(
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