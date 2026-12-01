@Override
public Unifier executeAction(String agName, Action act) throws AILexception {
    String functor = act.getFunctor();

    applyWhen("move_to".equals(functor), () -> moveTo(agName, act));
    applyWhen("lift_rubble".equals(functor), () -> liftRubble(agName));
    applyWhen("drop".equals(functor), () -> dropRubble(agName));

    super.executeAction(agName, act);
    logWarningMessages();

    return new Unifier();
}

private void moveTo(String agName, Action act) {
    double x = ((NumberTerm) act.getTerm(0)).solve();
    double y = ((NumberTerm) act.getTerm(1)).solve();

    removePercept(agName, positionPredicate("at", robot_x, robot_y));
    addPercept(agName, positionPredicate("at", x, y));

    robot_x = x;
    robot_y = y;

    revealRubble(agName, rubble1_x, rubble1_y, robot_rubble1);
    revealRubble(agName, rubble2_x, rubble2_y, robot_rubble2);
    revealRubble(agName, rubble3_x, rubble3_y, robot_rubble3);

    applyWhen(isRobotAt(siren_x, siren_y), () -> soundWarning(agName));
    applyWhen(isRobotAt(allclear_x, allclear_y), () -> clearWarning(agName));
}

private void revealRubble(
        String agName, double rubbleX, double rubbleY, boolean carried) {
    applyWhen(
            !carried & isRobotAt(rubbleX, rubbleY),
            () -> addPercept(
                    agName, positionPredicate("rubble", rubbleX, rubbleY)));
}

private void soundWarning(String agName) {
    warning_message = true;
    addPercept(agName, new Predicate("warning"));
}

private void clearWarning(String agName) {
    nowarning_message = true;
    removePercept(agName, new Predicate("warning"));
}

private void liftRubble(String agName) {
    boolean liftFirst =
            isRobotAt(rubble1_x, rubble1_y) & !robot_rubble1;
    boolean liftSecond =
            robot_x != rubble1_x
                    & isRobotAt(rubble2_x, rubble2_y)
                    & !robot_rubble2;

    applyWhen(liftFirst, () -> liftFirstRubble(agName));
    applyWhen(liftSecond, () -> liftSecondRubble(agName));
}

private void liftFirstRubble(String agName) {
    removePercept(
            agName, positionPredicate("rubble", rubble1_x, rubble1_y));
    addPercept(agName, holdingRubblePredicate());
    robot_rubble1 = true;
}

private void liftSecondRubble(String agName) {
    removePercept(
            agName, positionPredicate("rubble", rubble2_x, rubble2_y));
    addPercept(agName, holdingRubblePredicate());
    robot_rubble2 = true;
}

private void dropRubble(String agName) {
    boolean dropFirst = robot_rubble1;
    boolean dropSecond = !dropFirst & robot_rubble2;

    applyWhen(dropFirst, () -> dropFirstRubble(agName));
    applyWhen(dropSecond, () -> dropSecondRubble(agName));
}

private void dropFirstRubble(String agName) {
    robot_rubble1 = false;
    rubble1_x = robot_x;
    rubble1_y = robot_y;
    updateDroppedRubblePercepts(agName, rubble1_x, rubble1_y);
}

private void dropSecondRubble(String agName) {
    robot_rubble2 = false;
    rubble2_x = robot_x;
    rubble2_y = robot_y;
    updateDroppedRubblePercepts(agName, rubble2_x, rubble2_y);
}

private void updateDroppedRubblePercepts(
        String agName, double rubbleX, double rubbleY) {
    removePercept(agName, holdingRubblePredicate());
    addPercept(
            agName, positionPredicate("rubble", rubbleX, rubbleY));
}

private boolean isRobotAt(double x, double y) {
    return robot_x == x & robot_y == y;
}

private Predicate positionPredicate(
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

private void logWarningMessages() {
    applyWhen(warning_message, this::logWarningStarted);
    applyWhen(nowarning_message, this::logWarningStopped);
}

private void logWarningStarted() {
    AJPFLogger.info(logname, "Warning is Sounding");
    warning_message = false;
}

private void logWarningStopped() {
    AJPFLogger.info(logname, "Warning Ceases");
    nowarning_message = false;
}

private void applyWhen(boolean condition, Runnable action) {
    if (condition) {
        action.run();
    }
}