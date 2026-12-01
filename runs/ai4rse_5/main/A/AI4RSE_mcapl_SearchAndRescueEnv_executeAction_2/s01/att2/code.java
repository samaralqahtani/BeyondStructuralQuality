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

    if (warning_message) {
        AJPFLogger.info(logname, "Warning is Sounding");
        warning_message = false;
    }

    if (nowarning_message) {
        AJPFLogger.info(logname, "Warning Ceases");
        nowarning_message = false;
    }

    return unifier;
}

private void moveTo(String agName, Action act) {
    double newX = ((NumberTerm) act.getTerm(0)).solve();
    double newY = ((NumberTerm) act.getTerm(1)).solve();

    removePercept(agName, createPositionPredicate("at", robot_x, robot_y));
    addPercept(agName, createPositionPredicate("at", newX, newY));

    robot_x = newX;
    robot_y = newY;

    double[] rubbleX = {rubble1_x, rubble2_x, rubble3_x};
    double[] rubbleY = {rubble1_y, rubble2_y, rubble3_y};
    boolean[] carried = {robot_rubble1, robot_rubble2, robot_rubble3};

    for (int i = 0; i < rubbleX.length; i++) {
        if (carried[i]) {
            continue;
        }
        if (isRobotAt(rubbleX[i], rubbleY[i])) {
            addPercept(
                agName,
                createPositionPredicate("rubble", rubbleX[i], rubbleY[i])
            );
        }
    }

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
    double[] rubbleX = {rubble1_x, rubble2_x};
    double[] rubbleY = {rubble1_y, rubble2_y};
    boolean[] carried = {robot_rubble1, robot_rubble2};

    for (int i = 0; i < rubbleX.length; i++) {
        if (robot_x != rubbleX[i]) {
            continue;
        }
        if (robot_y != rubbleY[i]) {
            break;
        }
        if (carried[i]) {
            break;
        }

        removePercept(
            agName,
            createPositionPredicate("rubble", rubbleX[i], rubbleY[i])
        );

        Predicate holding = new Predicate("holding");
        holding.addTerm(new Predicate("rubble"));
        addPercept(agName, holding);

        carried[i] = true;
        break;
    }

    robot_rubble1 = carried[0];
    robot_rubble2 = carried[1];
}

private void dropRubble(String agName) {
    double[] rubbleX = {rubble1_x, rubble2_x};
    double[] rubbleY = {rubble1_y, rubble2_y};
    boolean[] carried = {robot_rubble1, robot_rubble2};

    for (int i = 0; i < carried.length; i++) {
        if (!carried[i]) {
            continue;
        }

        carried[i] = false;
        rubbleX[i] = robot_x;
        rubbleY[i] = robot_y;

        Predicate holding = new Predicate("holding");
        holding.addTerm(new Predicate("rubble"));
        removePercept(agName, holding);

        addPercept(
            agName,
            createPositionPredicate("rubble", rubbleX[i], rubbleY[i])
        );
        break;
    }

    rubble1_x = rubbleX[0];
    rubble1_y = rubbleY[0];
    robot_rubble1 = carried[0];

    rubble2_x = rubbleX[1];
    rubble2_y = rubbleY[1];
    robot_rubble2 = carried[1];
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