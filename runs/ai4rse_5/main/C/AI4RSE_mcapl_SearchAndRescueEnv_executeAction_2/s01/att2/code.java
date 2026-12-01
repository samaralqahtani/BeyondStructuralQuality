@Override
public Unifier executeAction(String agName, Action act) throws AILexception {
    Rubble[] rubble = createRubbleState();

    switch (act.getFunctor()) {
        case "move_to":
            moveTo(agName, act, rubble);
            break;
        case "lift_rubble":
            liftRubble(agName, rubble);
            break;
        case "drop":
            dropRubble(agName, rubble);
            break;
        default:
            break;
    }

    updateRubbleState(rubble);
    super.executeAction(agName, act);
    logPendingWarnings();

    return new Unifier();
}

private void moveTo(String agName, Action act, Rubble[] rubble) {
    double x = ((NumberTerm) act.getTerm(0)).solve();
    double y = ((NumberTerm) act.getTerm(1)).solve();

    removePercept(agName, createLocationPredicate("at", robot_x, robot_y));
    addPercept(agName, createLocationPredicate("at", x, y));

    robot_x = x;
    robot_y = y;

    for (Rubble item : rubble) {
        addRubblePerceptIfVisible(agName, item);
    }

    updateWarningPercept(agName);
}

private void addRubblePerceptIfVisible(String agName, Rubble rubble) {
    if (isRobotAt(rubble.x, rubble.y) && !rubble.carried) {
        addPercept(
                agName,
                createLocationPredicate("rubble", rubble.x, rubble.y));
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

private void liftRubble(String agName, Rubble[] rubble) {
    for (int index = 0; index < 2; index++) {
        Rubble item = rubble[index];

        if (robot_x == item.x) {
            liftRubbleIfPossible(agName, item);
            return;
        }
    }
}

private void liftRubbleIfPossible(String agName, Rubble rubble) {
    if (isRobotAt(rubble.x, rubble.y) && !rubble.carried) {
        removePercept(
                agName,
                createLocationPredicate("rubble", rubble.x, rubble.y));
        addPercept(agName, createHoldingRubblePredicate());
        rubble.carried = true;
    }
}

private void dropRubble(String agName, Rubble[] rubble) {
    for (int index = 0; index < 2; index++) {
        Rubble item = rubble[index];

        if (item.carried) {
            item.carried = false;
            item.x = robot_x;
            item.y = robot_y;

            removePercept(agName, createHoldingRubblePredicate());
            addPercept(
                    agName,
                    createLocationPredicate("rubble", item.x, item.y));
            return;
        }
    }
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

private void logPendingWarnings() {
    logIfRequested(warning_message, "Warning is Sounding");
    warning_message = false;

    logIfRequested(nowarning_message, "Warning Ceases");
    nowarning_message = false;
}

private void logIfRequested(boolean requested, String message) {
    if (requested) {
        AJPFLogger.info(logname, message);
    }
}

private Rubble[] createRubbleState() {
    return new Rubble[] {
        new Rubble(rubble1_x, rubble1_y, robot_rubble1),
        new Rubble(rubble2_x, rubble2_y, robot_rubble2),
        new Rubble(rubble3_x, rubble3_y, robot_rubble3)
    };
}

private void updateRubbleState(Rubble[] rubble) {
    rubble1_x = rubble[0].x;
    rubble1_y = rubble[0].y;
    robot_rubble1 = rubble[0].carried;

    rubble2_x = rubble[1].x;
    rubble2_y = rubble[1].y;
    robot_rubble2 = rubble[1].carried;

    rubble3_x = rubble[2].x;
    rubble3_y = rubble[2].y;
    robot_rubble3 = rubble[2].carried;
}

private static final class Rubble {
    private double x;
    private double y;
    private boolean carried;

    private Rubble(double x, double y, boolean carried) {
        this.x = x;
        this.y = y;
        this.carried = carried;
    }
}