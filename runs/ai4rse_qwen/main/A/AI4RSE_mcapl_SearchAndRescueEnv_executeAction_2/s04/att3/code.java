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
    Rubble[] rubbles = {
        new Rubble(rubble1_x, rubble1_y, robot_rubble1),
        new Rubble(rubble2_x, rubble2_y, robot_rubble2),
        new Rubble(rubble3_x, rubble3_y, robot_rubble3)
    };
    
    for (Rubble rubble : rubbles) {
        if (!rubble.isCleared() && isAtPosition(rubble.x, rubble.y)) {
            addRubblePercept(agName, rubble.x, rubble.y);
        }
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
    RubbleHandler[] handlers = {
        new RubbleHandler(rubble1_x, rubble1_y, () -> !robot_rubble1, () -> robot_rubble1 = true),
        new RubbleHandler(rubble2_x, rubble2_y, () -> !robot_rubble2, () -> robot_rubble2 = true),
        new RubbleHandler(rubble3_x, rubble3_y, () -> !robot_rubble3, () -> robot_rubble3 = true)
    };
    
    for (RubbleHandler handler : handlers) {
        if (handler.shouldProcess()) {
            processRubbleLift(agName, handler.x, handler.y, handler.setCleared);
            break;
        }
    }
}

private void processRubbleLift(String agName, double x, double y, Runnable setCleared) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    removePercept(agName, rubble);
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
    
    setCleared.run();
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

private void dropRubble(String agName, double x, double y, Runnable clearFlag) {
    clearFlag.run();
    
    // Update rubble position to current robot position
    // Note: This requires updating the appropriate rubble coordinates
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);
    
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(robot_x));
    rubble.addTerm(new NumberTermImpl(robot_y));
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

// Helper classes to reduce duplication
private static class Rubble {
    final double x, y;
    final boolean cleared;
    
    Rubble(double x, double y, boolean cleared) {
        this.x = x;
        this.y = y;
        this.cleared = cleared;
    }
    
    boolean isCleared() {
        return cleared;
    }
}

private static class RubbleHandler {
    final double x, y;
    final Supplier<Boolean> shouldProcess;
    final Runnable setCleared;
    
    RubbleHandler(double x, double y, Supplier<Boolean> shouldProcess, Runnable setCleared) {
        this.x = x;
        this.y = y;
        this.shouldProcess = shouldProcess;
        this.setCleared = setCleared;
    }
    
    boolean shouldProcess() {
        return isAtRobotPosition() && shouldProcess.get();
    }
    
    private boolean isAtRobotPosition() {
        return robot_x == x && robot_y == y;
    }
}