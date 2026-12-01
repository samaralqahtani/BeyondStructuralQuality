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
    checkForRubble(agName);
    checkForWarning(agName, x, y);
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

private void checkForRubble(String agName) {
    if (!robot_rubble1 && robotAt(rubble1_x, rubble1_y)) {
        addRubblePercept(agName, rubble1_x, rubble1_y);
    }
    
    if (!robot_rubble2 && robotAt(rubble2_x, rubble2_y)) {
        addRubblePercept(agName, rubble2_x, rubble2_y);
    }
    
    if (!robot_rubble3 && robotAt(rubble3_x, rubble3_y)) {
        addRubblePercept(agName, rubble3_x, rubble3_y);
    }
}

private boolean robotAt(double x, double y) {
    return robot_x == x && robot_y == y;
}

private void addRubblePercept(String agName, double x, double y) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    addPercept(agName, rubble);
}

private void checkForWarning(String agName, double x, double y) {
    if (x == siren_x && y == siren_y) {
        Predicate warning = new Predicate("warning");
        warning_message = true;
        addPercept(agName, warning);
    } else if (x == allclear_x && y == allclear_y) {
        Predicate warning = new Predicate("warning");
        nowarning_message = true;
        removePercept(agName, warning);
    }
}

private void handleLiftRubble(String agName) {
    RubbleInfo[] rubbles = {
        new RubbleInfo(rubble1_x, rubble1_y, robot_rubble1, 1),
        new RubbleInfo(rubble2_x, rubble2_y, robot_rubble2, 2),
        new RubbleInfo(rubble3_x, rubble3_y, robot_rubble3, 3)
    };
    
    for (RubbleInfo rubble : rubbles) {
        if (robotAt(rubble.x, rubble.y) && !rubble.lifted) {
            liftRubble(agName, rubble);
            break;
        }
    }
}

private void liftRubble(String agName, RubbleInfo rubble) {
    Predicate rubblePred = new Predicate("rubble");
    rubblePred.addTerm(new NumberTermImpl(rubble.x));
    rubblePred.addTerm(new NumberTermImpl(rubble.y));
    removePercept(agName, rubblePred);
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
    
    updateRubbleState(rubble.id, true);
}

private void handleDrop(String agName) {
    if (robot_rubble1) {
        dropRubble(agName, 1, robot_x, robot_y);
    } else if (robot_rubble2) {
        dropRubble(agName, 2, robot_x, robot_y);
    } else if (robot_rubble3) {
        dropRubble(agName, 3, robot_x, robot_y);
    }
}

private void dropRubble(String agName, int rubbleId, double x, double y) {
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);
    
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    addPercept(agName, rubble);
    
    updateRubblePosition(rubbleId, x, y);
    updateRubbleState(rubbleId, false);
}

private void updateRubblePosition(int rubbleId, double x, double y) {
    switch (rubbleId) {
        case 1: 
            rubble1_x = x;
            rubble1_y = y;
            break;
        case 2: 
            rubble2_x = x;
            rubble2_y = y;
            break;
        case 3: 
            rubble3_x = x;
            rubble3_y = y;
            break;
    }
}

private void updateRubbleState(int rubbleId, boolean lifted) {
    switch (rubbleId) {
        case 1: robot_rubble1 = lifted; break;
        case 2: robot_rubble2 = lifted; break;
        case 3: robot_rubble3 = lifted; break;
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

private static class RubbleInfo {
    final double x;
    final double y;
    final boolean lifted;
    final int id;
    
    RubbleInfo(double x, double y, boolean lifted, int id) {
        this.x = x;
        this.y = y;
        this.lifted = lifted;
        this.id = id;
    }
}