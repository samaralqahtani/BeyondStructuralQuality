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
    checkAndHandleWarning(agName, x, y);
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
    checkAndAddRubblePercept(agName, rubble1_x, rubble1_y, robot_rubble1);
    checkAndAddRubblePercept(agName, rubble2_x, rubble2_y, robot_rubble2);
    checkAndAddRubblePercept(agName, rubble3_x, rubble3_y, robot_rubble3);
}

private void checkAndAddRubblePercept(String agName, double rubbleX, double rubbleY, boolean robotHasRubble) {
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

private void checkAndHandleWarning(String agName, double x, double y) {
    if (y == siren_y && x == siren_x) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    }
    
    if (y == allclear_y && x == allclear_x) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void handleLiftRubble(String agName) {
    if (!robot_rubble1 && isAtLocation(rubble1_x, rubble1_y)) {
        liftRubbleAtLocation(agName, rubble1_x, rubble1_y, 1);
    } else if (!robot_rubble2 && isAtLocation(rubble2_x, rubble2_y)) {
        liftRubbleAtLocation(agName, rubble2_x, rubble2_y, 2);
    }
}

private boolean isAtLocation(double targetX, double targetY) {
    return robot_x == targetX && robot_y == targetY;
}

private void liftRubbleAtLocation(String agName, double x, double y, int rubbleNum) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    removePercept(agName, rubble);
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
    
    if (rubbleNum == 1) {
        robot_rubble1 = true;
    } else if (rubbleNum == 2) {
        robot_rubble2 = true;
    }
}

private void handleDrop(String agName) {
    if (robot_rubble1) {
        dropRubble(agName, 1);
    } else if (robot_rubble2) {
        dropRubble(agName, 2);
    }
}

private void dropRubble(String agName, int rubbleNum) {
    double x = robot_x;
    double y = robot_y;
    
    if (rubbleNum == 1) {
        robot_rubble1 = false;
        rubble1_x = x;
        rubble1_y = y;
    } else if (rubbleNum == 2) {
        robot_rubble2 = false;
        rubble2_x = x;
        rubble2_y = y;
    }
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);
    
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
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