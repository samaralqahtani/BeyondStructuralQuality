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
    Rubble[] rubbles = {
        new Rubble(rubble1_x, rubble1_y, () -> robot_rubble1, (v) -> robot_rubble1 = v),
        new Rubble(rubble2_x, rubble2_y, () -> robot_rubble2, (v) -> robot_rubble2 = v),
        new Rubble(rubble3_x, rubble3_y, () -> robot_rubble3, (v) -> robot_rubble3 = v)
    };
    
    for (Rubble rubble : rubbles) {
        if (robotAtRubble(robot_x, robot_y, rubble.x, rubble.y) && !rubble.getFlag()) {
            processRubbleLift(agName, rubble);
            break;
        }
    }
}

private void processRubbleLift(String agName, Rubble rubble) {
    Predicate rubblePred = new Predicate("rubble");
    rubblePred.addTerm(new NumberTermImpl(rubble.x));
    rubblePred.addTerm(new NumberTermImpl(rubble.y));
    removePercept(agName, rubblePred);
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
    
    rubble.setFlag(true);
}

private void handleDrop(String agName) {
    Rubble[] rubbles = {
        new Rubble(rubble1_x, rubble1_y, () -> robot_rubble1, (v) -> robot_rubble1 = v),
        new Rubble(rubble2_x, rubble2_y, () -> robot_rubble2, (v) -> robot_rubble2 = v),
        new Rubble(rubble3_x, rubble3_y, () -> robot_rubble3, (v) -> robot_rubble3 = v)
    };
    
    for (Rubble rubble : rubbles) {
        if (rubble.getFlag()) {
            dropRubble(agName, rubble);
            break;
        }
    }
}

private void dropRubble(String agName, Rubble rubble) {
    rubble.setFlag(false);
    
    double x = robot_x;
    double y = robot_y;
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);
    
    Predicate rubblePred = new Predicate("rubble");
    rubblePred.addTerm(new NumberTermImpl(x));
    rubblePred.addTerm(new NumberTermImpl(y));
    addPercept(agName, rubblePred);
    
    // Update the rubble coordinates
    if (rubble == getRubble(1)) rubble1_x = x; rubble1_y = y;
    if (rubble == getRubble(2)) rubble2_x = x; rubble2_y = y;
    if (rubble == getRubble(3)) rubble3_x = x; rubble3_y = y;
}

private Rubble getRubble(int index) {
    switch (index) {
        case 1: return new Rubble(rubble1_x, rubble1_y, () -> robot_rubble1, (v) -> robot_rubble1 = v);
        case 2: return new Rubble(rubble2_x, rubble2_y, () -> robot_rubble2, (v) -> robot_rubble2 = v);
        case 3: return new Rubble(rubble3_x, rubble3_y, () -> robot_rubble3, (v) -> robot_rubble3 = v);
        default: return null;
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

private static class Rubble {
    final double x;
    final double y;
    final java.util.function.Supplier<Boolean> getter;
    final java.util.function.Consumer<Boolean> setter;
    
    Rubble(double x, double y, java.util.function.Supplier<Boolean> getter, java.util.function.Consumer<Boolean> setter) {
        this.x = x;
        this.y = y;
        this.getter = getter;
        this.setter = setter;
    }
    
    boolean getFlag() {
        return getter.get();
    }
    
    void setFlag(boolean value) {
        setter.accept(value);
    }
}