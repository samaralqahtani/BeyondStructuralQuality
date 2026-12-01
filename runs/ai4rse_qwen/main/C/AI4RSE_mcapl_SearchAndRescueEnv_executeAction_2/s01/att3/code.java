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
    
    logMessages();
    
    return u;
}

private void handleMoveTo(String agName, Action act) throws AILexception {
    double x = ((NumberTerm) act.getTerm(0)).solve();
    double y = ((NumberTerm) act.getTerm(1)).solve();
    
    updateRobotPosition(agName, x, y);
    checkAndAddRubblePercepts(agName);
    checkAndAddWarningPercepts(agName);
}

private void updateRobotPosition(String agName, double x, double y) {
    Predicate old_pos = new Predicate("at");
    old_pos.addTerm(new NumberTermImpl(robot_x));
    old_pos.addTerm(new NumberTermImpl(robot_y));
    removePercept(agName, old_pos);
    
    Predicate at = new Predicate("at");
    at.addTerm(new NumberTermImpl(x));
    at.addTerm(new NumberTermImpl(y));
    addPercept(agName, at);
    
    robot_x = x;
    robot_y = y;
}

private void checkAndAddRubblePercepts(String agName) {
    checkRubbleLocation(agName, rubble1_x, rubble1_y, robot_rubble1);
    checkRubbleLocation(agName, rubble2_x, rubble2_y, robot_rubble2);
    checkRubbleLocation(agName, rubble3_x, rubble3_y, robot_rubble3);
}

private void checkRubbleLocation(String agName, double rubbleX, double rubbleY, boolean robotHasRubble) {
    if (robot_y == rubbleY && robot_x == rubbleX && !robotHasRubble) {
        addRubblePercept(agName, rubbleX, rubbleY);
    }
}

private void addRubblePercept(String agName, double x, double y) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    addPercept(agName, rubble);
}

private void checkAndAddWarningPercepts(String agName) {
    if (robot_y == siren_y && robot_x == siren_x) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    }
    
    if (robot_y == allclear_y && robot_x == allclear_x) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void handleLiftRubble(String agName) {
    if (shouldLiftRubble(rubble1_x, rubble1_y, robot_rubble1)) {
        liftRubbleAtLocation(agName, rubble1_x, rubble1_y);
        robot_rubble1 = true;
    } else if (shouldLiftRubble(rubble2_x, rubble2_y, robot_rubble2)) {
        liftRubbleAtLocation(agName, rubble2_x, rubble2_y);
        robot_rubble2 = true;
    }
}

private boolean shouldLiftRubble(double rubbleX, double rubbleY, boolean robotHasRubble) {
    return robot_x == rubbleX && robot_y == rubbleY && !robotHasRubble;
}

private void liftRubbleAtLocation(String agName, double x, double y) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    removePercept(agName, rubble);
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
}

private void handleDrop(String agName) {
    if (robot_rubble1) {
        dropRubble(agName, 1);
        robot_rubble1 = false;
    } else if (robot_rubble2) {
        dropRubble(agName, 2);
        robot_rubble2 = false;
    }
}

private void dropRubble(String agName, int rubbleNum) {
    double rubbleX = robot_x;
    double rubbleY = robot_y;
    
    if (rubbleNum == 1) {
        rubble1_x = rubbleX;
        rubble1_y = rubbleY;
    } else {
        rubble2_x = rubbleX;
        rubble2_y = rubbleY;
    }
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);
    
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(rubbleX));
    rubble.addTerm(new NumberTermImpl(rubbleY));
    addPercept(agName, rubble);
}

private void logMessages() {
    if (warning_message) {
        AJPFLogger.info(logname, "Warning is Sounding");
        warning_message = false;
    }
    
    if (nowarning_message) {
        AJPFLogger.info(logname, "Warning Ceases");
        nowarning_message = false;
    }
}