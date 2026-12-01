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
    if (!robot_rubble1 && isAtPosition(rubble1_x, rubble1_y)) {
        addRubblePercept(agName, rubble1_x, rubble1_y);
    }
    
    if (!robot_rubble2 && isAtPosition(rubble2_x, rubble2_y)) {
        addRubblePercept(agName, rubble2_x, rubble2_y);
    }

    if (!robot_rubble3 && isAtPosition(rubble3_x, rubble3_y)) {
        addRubblePercept(agName, rubble3_x, rubble3_y);
    }
}

private boolean isAtPosition(double x, double y) {
    return robot_x == x && robot_y == y;
}

private void addRubblePercept(String agName, double x, double y) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    addPercept(agName, rubble);
}

private void checkAndHandleWarningPercepts(String agName) {
    if (isAtPosition(siren_x, siren_y)) {
        Predicate warning = new Predicate("warning");
        warning_message = true;
        addPercept(agName, warning);
    }

    if (isAtPosition(allclear_x, allclear_y)) {
        Predicate warning = new Predicate("warning");
        nowarning_message = true;
        removePercept(agName, warning);
    }
}

private void handleLiftRubble(String agName) {
    if (!robot_rubble1 && isAtPosition(rubble1_x, rubble1_y)) {
        processRubbleLift(agName, rubble1_x, rubble1_y, 1);
    } else if (!robot_rubble2 && isAtPosition(rubble2_x, rubble2_y)) {
        processRubbleLift(agName, rubble2_x, rubble2_y, 2);
    }
}

private void processRubbleLift(String agName, double x, double y, int rubbleNum) {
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
    double rubbleX = robot_x;
    double rubbleY = robot_y;
    
    if (rubbleNum == 1) {
        robot_rubble1 = false;
        rubble1_x = rubbleX;
        rubble1_y = rubbleY;
    } else if (rubbleNum == 2) {
        robot_rubble2 = false;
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