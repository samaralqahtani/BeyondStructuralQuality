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
    
    checkForRubble(agName, x, y);
    checkForSiren(agName, x, y);
    checkForAllClear(agName, x, y);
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

private void checkForRubble(String agName, double x, double y) {
    RubbleLocation[] locations = {
        new RubbleLocation(rubble1_x, rubble1_y, () -> robot_rubble1, (val) -> {robot_rubble1 = val;}),
        new RubbleLocation(rubble2_x, rubble2_y, () -> robot_rubble2, (val) -> {robot_rubble2 = val;}),
        new RubbleLocation(rubble3_x, rubble3_y, () -> robot_rubble3, (val) -> {robot_rubble3 = val;})
    };
    
    for (RubbleLocation location : locations) {
        if (y == location.y && x == location.x && !location.getFlag()) {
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

private void checkForSiren(String agName, double x, double y) {
    if (y == siren_y && x == siren_x) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    }
}

private void checkForAllClear(String agName, double x, double y) {
    if (y == allclear_y && x == allclear_x) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void handleLiftRubble(String agName) {
    RubbleInfo[] rubbles = {
        new RubbleInfo(rubble1_x, rubble1_y, () -> robot_rubble1, (val) -> {robot_rubble1 = val;}),
        new RubbleInfo(rubble2_x, rubble2_y, () -> robot_rubble2, (val) -> {robot_rubble2 = val;})
    };
    
    for (RubbleInfo rubble : rubbles) {
        if (robot_x == rubble.x && robot_y == rubble.y && !rubble.getFlag()) {
            liftRubbleAtLocation(agName, rubble.x, rubble.y);
            break;
        }
    }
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
        dropRubble(agName, rubble1_x, rubble1_y, () -> robot_rubble1, (val) -> {robot_rubble1 = val;});
    } else if (robot_rubble2) {
        dropRubble(agName, rubble2_x, rubble2_y, () -> robot_rubble2, (val) -> {robot_rubble2 = val;});
    }
}

private void dropRubble(String agName, double rubbleX, double rubbleY, 
                        java.util.function.BooleanSupplier getFlag, 
                        java.util.function.Consumer<Boolean> setFlag) {
    setFlag.accept(false);
    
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

// Helper classes to encapsulate rubble location data
private static class RubbleLocation {
    final double x, y;
    final java.util.function.BooleanSupplier getFlag;
    final java.util.function.Consumer<Boolean> setFlag;
    
    RubbleLocation(double x, double y, 
                   java.util.function.BooleanSupplier getFlag,
                   java.util.function.Consumer<Boolean> setFlag) {
        this.x = x;
        this.y = y;
        this.getFlag = getFlag;
        this.setFlag = setFlag;
    }
    
    boolean getFlag() {
        return getFlag.get();
    }
}

private static class RubbleInfo {
    final double x, y;
    final java.util.function.BooleanSupplier getFlag;
    final java.util.function.Consumer<Boolean> setFlag;
    
    RubbleInfo(double x, double y, 
               java.util.function.BooleanSupplier getFlag,
               java.util.function.Consumer<Boolean> setFlag) {
        this.x = x;
        this.y = y;
        this.getFlag = getFlag;
        this.setFlag = setFlag;
    }
    
    boolean getFlag() {
        return getFlag.get();
    }
}