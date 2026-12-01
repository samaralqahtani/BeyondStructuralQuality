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
    logWarningMessages();
    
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
    RubbleLocation[] rubbles = {
        new RubbleLocation(rubble1_x, rubble1_y, () -> robot_rubble1, null),
        new RubbleLocation(rubble2_x, rubble2_y, () -> robot_rubble2, null),
        new RubbleLocation(rubble3_x, rubble3_y, () -> robot_rubble3, null)
    };
    
    for (RubbleLocation rubble : rubbles) {
        if (!rubble.flagGetter.get() && robot_x == rubble.x && robot_y == rubble.y) {
            addPercept(agName, createRubblePredicate(rubble.x, rubble.y));
        }
    }
}

private void checkAndHandleWarningPercepts(String agName) {
    if (robot_x == siren_x && robot_y == siren_y) {
        warning_message = true;
        addPercept(agName, new Predicate("warning"));
    }
    
    if (robot_x == allclear_x && robot_y == allclear_y) {
        nowarning_message = true;
        removePercept(agName, new Predicate("warning"));
    }
}

private void handleLiftRubble(String agName) {
    RubbleLocation[] rubbles = {
        new RubbleLocation(rubble1_x, rubble1_y, () -> robot_rubble1, (b) -> robot_rubble1 = b),
        new RubbleLocation(rubble2_x, rubble2_y, () -> robot_rubble2, (b) -> robot_rubble2 = b)
    };
    
    for (int i = 0; i < rubbles.length; i++) {
        RubbleLocation rubble = rubbles[i];
        if (!rubble.flagGetter.get() && robot_x == rubble.x && robot_y == rubble.y) {
            liftRubbleAtLocation(agName, rubble.x, rubble.y, i + 1);
            break;
        }
    }
}

private void liftRubbleAtLocation(String agName, double x, double y, int rubbleIndex) {
    removePercept(agName, createRubblePredicate(x, y));
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
    
    if (rubbleIndex == 1) {
        robot_rubble1 = true;
    } else if (rubbleIndex == 2) {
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

private void dropRubble(String agName, int rubbleIndex) {
    double[] coords = new double[2];
    
    if (rubbleIndex == 1) {
        robot_rubble1 = false;
        rubble1_x = robot_x;
        rubble1_y = robot_y;
        coords[0] = rubble1_x;
        coords[1] = rubble1_y;
    } else if (rubbleIndex == 2) {
        robot_rubble2 = false;
        rubble2_x = robot_x;
        rubble2_y = robot_y;
        coords[0] = rubble2_x;
        coords[1] = rubble2_y;
    }
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);
    
    addPercept(agName, createRubblePredicate(coords[0], coords[1]));
}

private Predicate createRubblePredicate(double x, double y) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    return rubble;
}

private void logWarningMessages() {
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
    final double x, y;
    final java.util.function.BooleanSupplier flagGetter;
    final java.util.function.Consumer<Boolean> flagSetter;
    
    RubbleLocation(double x, double y, java.util.function.BooleanSupplier flagGetter, 
                   java.util.function.Consumer<Boolean> flagSetter) {
        this.x = x;
        this.y = y;
        this.flagGetter = flagGetter;
        this.flagSetter = flagSetter;
    }
}