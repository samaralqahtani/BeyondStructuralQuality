public Unifier executeAction(String agName, Action act) throws AILexception {
    Unifier u = new Unifier();
    
    switch (act.getFunctor()) {
        case "move_to":
            handleMoveTo(agName, act);
            break;
        case "lift_rubble":
            handleLiftRubble(agName);
            break;
        case "drop":
            handleDrop(agName);
            break;
    }
    
    super.executeAction(agName, act);
    
    handleWarningMessages();
    
    return u;
}

private void handleMoveTo(String agName, Action act) throws AILexception {
    double x = ((NumberTerm) act.getTerm(0)).solve();
    double y = ((NumberTerm) act.getTerm(1)).solve();
    
    updateRobotPosition(agName, x, y);
    checkAndAddRubblePercepts(agName);
    checkAndHandleWarningPercepts(agName);
}

private void updateRobotPosition(String agName, double x, double y) {
    Predicate oldPos = createAtPredicate(robot_x, robot_y);
    removePercept(agName, oldPos);
    
    Predicate newPos = createAtPredicate(x, y);
    addPercept(agName, newPos);
    
    robot_x = x;
    robot_y = y;
}

private void checkAndAddRubblePercepts(String agName) {
    RubbleInfo[] rubbles = {
        new RubbleInfo(rubble1_x, rubble1_y, robot_rubble1),
        new RubbleInfo(rubble2_x, rubble2_y, robot_rubble2),
        new RubbleInfo(rubble3_x, rubble3_y, robot_rubble3)
    };
    
    for (RubbleInfo rubble : rubbles) {
        if (robotAtPosition(rubble.x, rubble.y) && !rubble.cleared) {
            addPercept(agName, createRubblePredicate(rubble.x, rubble.y));
        }
    }
}

private void checkAndHandleWarningPercepts(String agName) {
    if (robotAtPosition(siren_x, siren_y)) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    }

    if (robotAtPosition(allclear_x, allclear_y)) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void handleLiftRubble(String agName) {
    RubbleInfo[] rubbles = {
        new RubbleInfo(rubble1_x, rubble1_y, robot_rubble1, this::setRubble1Cleared),
        new RubbleInfo(rubble2_x, rubble2_y, robot_rubble2, this::setRubble2Cleared)
    };
    
    for (RubbleInfo rubble : rubbles) {
        if (robotAtPosition(rubble.x, rubble.y) && !rubble.cleared) {
            liftRubble(agName, rubble.x, rubble.y, rubble.setClearedCallback);
            break;
        }
    }
}

private void liftRubble(String agName, double x, double y, Runnable setClearedCallback) {
    removePercept(agName, createRubblePredicate(x, y));
    addPercept(agName, createHoldingRubblePredicate());
    setClearedCallback.run();
}

private void handleDrop(String agName) {
    if (robot_rubble1) {
        dropRubble(agName, rubble1_x, rubble1_y, this::setRubble1Dropped);
    } else if (robot_rubble2) {
        dropRubble(agName, rubble2_x, rubble2_y, this::setRubble2Dropped);
    }
}

private void dropRubble(String agName, double rubbleX, double rubbleY, Runnable updatePositionCallback) {
    updatePositionCallback.run();
    
    removePercept(agName, createHoldingRubblePredicate());
    addPercept(agName, createRubblePredicate(rubbleX, rubbleY));
}

private void handleWarningMessages() {
    if (warning_message) {
        AJPFLogger.info(logname, "Warning is Sounding");
        warning_message = false;
    }
    
    if (nowarning_message) {
        AJPFLogger.info(logname, "Warning Ceases");
        nowarning_message = false;
    }
}

private Predicate createAtPredicate(double x, double y) {
    Predicate at = new Predicate("at");
    at.addTerm(new NumberTermImpl(x));
    at.addTerm(new NumberTermImpl(y));
    return at;
}

private Predicate createRubblePredicate(double x, double y) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    return rubble;
}

private Predicate createHoldingRubblePredicate() {
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    return holding;
}

private boolean robotAtPosition(double targetX, double targetY) {
    return robot_x == targetX && robot_y == targetY;
}

private void setRubble1Cleared() {
    robot_rubble1 = true;
}

private void setRubble2Cleared() {
    robot_rubble2 = true;
}

private void setRubble1Dropped() {
    robot_rubble1 = false;
    rubble1_x = robot_x;
    rubble1_y = robot_y;
}

private void setRubble2Dropped() {
    robot_rubble2 = false;
    rubble2_x = robot_x;
    rubble2_y = robot_y;
}

private static class RubbleInfo {
    final double x;
    final double y;
    final boolean cleared;
    final Runnable setClearedCallback;
    
    RubbleInfo(double x, double y, boolean cleared) {
        this(x, y, cleared, null);
    }
    
    RubbleInfo(double x, double y, boolean cleared, Runnable setClearedCallback) {
        this.x = x;
        this.y = y;
        this.cleared = cleared;
        this.setClearedCallback = setClearedCallback;
    }
}