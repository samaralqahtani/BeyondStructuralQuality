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
    checkAndHandleWarningPercepts(agName, x, y);
}

private void updateRobotPosition(String agName, double x, double y) {
    Predicate oldPos = createAtPredicate(robot_x, robot_y);
    Predicate newPos = createAtPredicate(x, y);
    
    removePercept(agName, oldPos);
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
    RubbleInfo[] rubbles = {
        new RubbleInfo(rubble1_x, rubble1_y, robot_rubble1),
        new RubbleInfo(rubble2_x, rubble2_y, robot_rubble2),
        new RubbleInfo(rubble3_x, rubble3_y, robot_rubble3)
    };
    
    for (RubbleInfo rubble : rubbles) {
        if (!rubble.cleared && robot_x == rubble.x && robot_y == rubble.y) {
            addRubblePercept(agName, rubble.x, rubble.y);
        }
    }
}

private void addRubblePercept(String agName, double x, double y) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    addPercept(agName, rubble);
}

private void checkAndHandleWarningPercepts(String agName, double x, double y) {
    if (x == siren_x && y == siren_y) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    }
    
    if (x == allclear_x && y == allclear_y) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void handleLiftRubble(String agName) {
    RubbleInfo[] rubbles = {
        new RubbleInfo(rubble1_x, rubble1_y, robot_rubble1, 1),
        new RubbleInfo(rubble2_x, rubble2_y, robot_rubble2, 2)
    };
    
    for (RubbleInfo rubble : rubbles) {
        if (robot_x == rubble.x && robot_y == rubble.y && !rubble.cleared) {
            liftSpecificRubble(agName, rubble.x, rubble.y, rubble.id);
            break;
        }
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
    
    updateRubbleState(rubbleId, true);
}

private void handleDrop(String agName) {
    if (robot_rubble1) {
        dropRubble(agName, 1);
    } else if (robot_rubble2) {
        dropRubble(agName, 2);
    }
}

private void dropRubble(String agName, int rubbleId) {
    double rubbleX = robot_x;
    double rubbleY = robot_y;
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);
    
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(rubbleX));
    rubble.addTerm(new NumberTermImpl(rubbleY));
    addPercept(agName, rubble);
    
    updateRubblePositionAndState(rubbleId, rubbleX, rubbleY, false);
}

private void updateRubbleState(int rubbleId, boolean state) {
    switch (rubbleId) {
        case 1:
            robot_rubble1 = state;
            break;
        case 2:
            robot_rubble2 = state;
            break;
    }
}

private void updateRubblePositionAndState(int rubbleId, double x, double y, boolean state) {
    switch (rubbleId) {
        case 1:
            rubble1_x = x;
            rubble1_y = y;
            robot_rubble1 = state;
            break;
        case 2:
            rubble2_x = x;
            rubble2_y = y;
            robot_rubble2 = state;
            break;
    }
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

private static class RubbleInfo {
    final double x;
    final double y;
    final boolean cleared;
    final int id;
    
    RubbleInfo(double x, double y, boolean cleared) {
        this(x, y, cleared, 0);
    }
    
    RubbleInfo(double x, double y, boolean cleared, int id) {
        this.x = x;
        this.y = y;
        this.cleared = cleared;
        this.id = id;
    }
}