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
    if (robot_y == rubble1_y && robot_x == rubble1_x && !robot_rubble1) {
        addRubblePercept(agName, rubble1_x, rubble1_y);
    }
    
    if (robot_y == rubble2_y && robot_x == rubble2_x && !robot_rubble2) {
        addRubblePercept(agName, rubble2_x, rubble2_y);
    }

    if (robot_y == rubble3_y && robot_x == rubble3_x && !robot_rubble3) {
        addRubblePercept(agName, rubble3_x, rubble3_y);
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
        addWarningPercept(agName);
    } else if (robot_y == allclear_y && robot_x == allclear_x) {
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
    if (robot_x == rubble1_x && robot_y == rubble1_y && !robot_rubble1) {
        liftRubble1(agName);
    } else if (robot_x == rubble2_x && robot_y == rubble2_y && !robot_rubble2) {
        liftRubble2(agName);
    }
}

private void liftRubble1(String agName) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(rubble1_x));
    rubble.addTerm(new NumberTermImpl(rubble1_y));
    removePercept(agName, rubble);
    
    addHoldingPercept(agName);
    robot_rubble1 = true;
}

private void liftRubble2(String agName) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(rubble2_x));
    rubble.addTerm(new NumberTermImpl(rubble2_y));
    removePercept(agName, rubble);
    
    addHoldingPercept(agName);
    robot_rubble2 = true;
}

private void addHoldingPercept(String agName) {
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
}

private void handleDrop(String agName) {
    if (robot_rubble1) {
        dropRubble1(agName);
    } else if (robot_rubble2) {
        dropRubble2(agName);
    }
}

private void dropRubble1(String agName) {
    robot_rubble1 = false;
    rubble1_x = robot_x;
    rubble1_y = robot_y;

    updateRubblePercept(agName, rubble1_x, rubble1_y);
}

private void dropRubble2(String agName) {
    robot_rubble2 = false;
    rubble2_x = robot_x;
    rubble2_y = robot_y;

    updateRubblePercept(agName, rubble2_x, rubble2_y);
}

private void updateRubblePercept(String agName, double x, double y) {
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