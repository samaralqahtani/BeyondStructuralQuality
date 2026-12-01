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
    Predicate oldPos = new Predicate("at");
    oldPos.addTerm(new NumberTermImpl(robot_x));
    oldPos.addTerm(new NumberTermImpl(robot_y));
    removePercept(agName, oldPos);
    
    Predicate newPos = new Predicate("at");
    newPos.addTerm(new NumberTermImpl(x));
    newPos.addTerm(new NumberTermImpl(y));
    addPercept(agName, newPos);
    
    robot_x = x;
    robot_y = y;
}

private void checkAndAddRubblePercepts(String agName) {
    RubbleLocation[] rubbles = {
        new RubbleLocation(rubble1_x, rubble1_y, robot_rubble1),
        new RubbleLocation(rubble2_x, rubble2_y, robot_rubble2),
        new RubbleLocation(rubble3_x, rubble3_y, robot_rubble3)
    };
    
    for (RubbleLocation rubble : rubbles) {
        if (robotAtLocation(rubble.x, rubble.y) && !rubble.cleared) {
            addRubblePercept(agName, rubble.x, rubble.y);
        }
    }
}

private boolean robotAtLocation(double x, double y) {
    return robot_x == x && robot_y == y;
}

private void addRubblePercept(String agName, double x, double y) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    addPercept(agName, rubble);
}

private void checkAndAddWarningPercepts(String agName) {
    if (robotAtLocation(siren_x, siren_y)) {
        addWarningPercept(agName);
    } else if (robotAtLocation(allclear_x, allclear_y)) {
        removeWarningPercept(agName);
    }
}

private void addWarningPercept(String agName) {
    Predicate warning = new Predicate("warning");
    warning_message = true;
    addPercept(agName, warning);
}

private void removeWarningPercept(String agName) {
    Predicate warning = new Predicate("warning");
    nowarning_message = true;
    removePercept(agName, warning);
}

private void handleLiftRubble(String agName) {
    if (robotAtLocation(rubble1_x, rubble1_y) && !robot_rubble1) {
        liftSpecificRubble(agName, rubble1_x, rubble1_y, 1);
    } else if (robotAtLocation(rubble2_x, rubble2_y) && !robot_rubble2) {
        liftSpecificRubble(agName, rubble2_x, rubble2_y, 2);
    }
}

private void liftSpecificRubble(String agName, double x, double y, int rubbleId) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    removePercept(agName, rubble);
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
    
    if (rubbleId == 1) {
        robot_rubble1 = true;
    } else if (rubbleId == 2) {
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

private void dropRubble(String agName, int rubbleId) {
    // Update rubble state
    if (rubbleId == 1) {
        robot_rubble1 = false;
        rubble1_x = robot_x;
        rubble1_y = robot_y;
    } else if (rubbleId == 2) {
        robot_rubble2 = false;
        rubble2_x = robot_x;
        rubble2_y = robot_y;
    }
    
    // Update percepts
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);
    
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(
        rubbleId == 1 ? rubble1_x : rubble2_x));
    rubble.addTerm(new NumberTermImpl(
        rubbleId == 1 ? rubble1_y : rubble2_y));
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

private static class RubbleLocation {
    final double x;
    final double y;
    final boolean cleared;
    
    RubbleLocation(double x, double y, boolean cleared) {
        this.x = x;
        this.y = y;
        this.cleared = cleared;
    }
}