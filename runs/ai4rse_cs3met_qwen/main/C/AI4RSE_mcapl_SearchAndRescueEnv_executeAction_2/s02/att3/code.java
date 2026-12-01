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
    RubbleLocation[] locations = {
        new RubbleLocation(rubble1_x, rubble1_y, robot_rubble1),
        new RubbleLocation(rubble2_x, rubble2_y, robot_rubble2),
        new RubbleLocation(rubble3_x, rubble3_y, robot_rubble3)
    };
    
    for (RubbleLocation location : locations) {
        if (robot_y == location.y && robot_x == location.x && !location.cleared) {
            addRubblePercept(agName, location.x, location.y);
        }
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
    Rubble[] rubbles = {
        new Rubble(rubble1_x, rubble1_y, robot_rubble1, 1),
        new Rubble(rubble2_x, rubble2_y, robot_rubble2, 2)
    };
    
    for (Rubble rubble : rubbles) {
        if (!rubble.cleared && isAtLocation(rubble.x, rubble.y)) {
            liftRubbleAtLocation(agName, rubble.x, rubble.y);
            markRubbleAsCleared(rubble.id);
            break;
        }
    }
}

private boolean isAtLocation(double targetX, double targetY) {
    return robot_x == targetX && robot_y == targetY;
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

private void markRubbleAsCleared(int rubbleId) {
    switch (rubbleId) {
        case 1: robot_rubble1 = true; break;
        case 2: robot_rubble2 = true; break;
        case 3: robot_rubble3 = true; break;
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
    
    updateRubblePosition(rubbleNum, x, y);
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);
    
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    addPercept(agName, rubble);
}

private void updateRubblePosition(int rubbleNum, double x, double y) {
    switch (rubbleNum) {
        case 1:
            robot_rubble1 = false;
            rubble1_x = x;
            rubble1_y = y;
            break;
        case 2:
            robot_rubble2 = false;
            rubble2_x = x;
            rubble2_y = y;
            break;
    }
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

private static class Rubble {
    final double x;
    final double y;
    final boolean cleared;
    final int id;
    
    Rubble(double x, double y, boolean cleared, int id) {
        this.x = x;
        this.y = y;
        this.cleared = cleared;
        this.id = id;
    }
}