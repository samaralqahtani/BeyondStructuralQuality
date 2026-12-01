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

private Predicate createAtPredicate(double x, double y) {
    Predicate at = new Predicate("at");
    at.addTerm(new NumberTermImpl(x));
    at.addTerm(new NumberTermImpl(y));
    return at;
}

private void checkAndAddRubblePercepts(String agName) {
    if (!robot_rubble1 && robotAtRubble(robot_x, robot_y, rubble1_x, rubble1_y)) {
        addRubblePercept(agName, rubble1_x, rubble1_y);
    }
    
    if (!robot_rubble2 && robotAtRubble(robot_x, robot_y, rubble2_x, rubble2_y)) {
        addRubblePercept(agName, rubble2_x, rubble2_y);
    }
    
    if (!robot_rubble3 && robotAtRubble(robot_x, robot_y, rubble3_x, rubble3_y)) {
        addRubblePercept(agName, rubble3_x, rubble3_y);
    }
}

private boolean robotAtRubble(double robotX, double robotY, double rubbleX, double rubbleY) {
    return robotX == rubbleX && robotY == rubbleY;
}

private void addRubblePercept(String agName, double x, double y) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    addPercept(agName, rubble);
}

private void checkAndHandleWarningPercepts(String agName) {
    if (robot_x == siren_x && robot_y == siren_y) {
        Predicate warning = new Predicate("warning");
        warning_message = true;
        addPercept(agName, warning);
    }
    
    if (robot_x == allclear_x && robot_y == allclear_y) {
        Predicate warning = new Predicate("warning");
        nowarning_message = true;
        removePercept(agName, warning);
    }
}

private void handleLiftRubble(String agName) {
    if (robotAtRubble(robot_x, robot_y, rubble1_x, rubble1_y) && !robot_rubble1) {
        processRubbleLift(agName, rubble1_x, rubble1_y, () -> robot_rubble1 = true);
    } else if (robotAtRubble(robot_x, robot_y, rubble2_x, rubble2_y) && !robot_rubble2) {
        processRubbleLift(agName, rubble2_x, rubble2_y, () -> robot_rubble2 = true);
    } else if (robotAtRubble(robot_x, robot_y, rubble3_x, rubble3_y) && !robot_rubble3) {
        processRubbleLift(agName, rubble3_x, rubble3_y, () -> robot_rubble3 = true);
    }
}

private void processRubbleLift(String agName, double x, double y, Runnable markAsLifted) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    removePercept(agName, rubble);
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
    
    markAsLifted.run();
}

private void handleDrop(String agName) {
    if (robot_rubble1) {
        dropRubble(agName, rubble1_x, rubble1_y, () -> robot_rubble1 = false);
    } else if (robot_rubble2) {
        dropRubble(agName, rubble2_x, rubble2_y, () -> robot_rubble2 = false);
    } else if (robot_rubble3) {
        dropRubble(agName, rubble3_x, rubble3_y, () -> robot_rubble3 = false);
    }
}

private void dropRubble(String agName, double x, double y, Runnable markAsDropped) {
    markAsDropped.run();
    
    x = robot_x;
    y = robot_y;
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);
    
    addRubblePercept(agName, x, y);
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