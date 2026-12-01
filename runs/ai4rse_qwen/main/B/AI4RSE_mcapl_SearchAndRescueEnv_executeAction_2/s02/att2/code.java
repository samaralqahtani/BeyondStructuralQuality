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

private void handleMoveTo(String agName, Action act) {
    double x = ((NumberTerm) act.getTerm(0)).solve();
    double y = ((NumberTerm) act.getTerm(1)).solve();
    
    updateRobotPosition(agName, x, y);
    checkForRubble(agName, x, y);
    checkForWarning(agName, x, y);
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

private void checkForRubble(String agName, double x, double y) {
    if (!robot_rubble1 && x == rubble1_x && y == rubble1_y) {
        addRubblePercept(agName, rubble1_x, rubble1_y);
    }
    
    if (!robot_rubble2 && x == rubble2_x && y == rubble2_y) {
        addRubblePercept(agName, rubble2_x, rubble2_y);
    }
    
    if (!robot_rubble3 && x == rubble3_x && y == rubble3_y) {
        addRubblePercept(agName, rubble3_x, rubble3_y);
    }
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
    }
    
    if (x == allclear_x && y == allclear_y) {
        Predicate warning = new Predicate("warning");
        nowarning_message = true;
        removePercept(agName, warning);
    }
}

private void handleLiftRubble(String agName) {
    RubbleInfo[] rubbles = {
        new RubbleInfo(rubble1_x, rubble1_y, () -> robot_rubble1, () -> robot_rubble1 = true),
        new RubbleInfo(rubble2_x, rubble2_y, () -> robot_rubble2, () -> robot_rubble2 = true),
        new RubbleInfo(rubble3_x, rubble3_y, () -> robot_rubble3, () -> robot_rubble3 = true)
    };
    
    for (RubbleInfo rubble : rubbles) {
        if (robot_x == rubble.x && robot_y == rubble.y && !rubble.isLifted.get()) {
            liftRubbleAtLocation(agName, rubble.x, rubble.y, rubble.setLifted);
            break;
        }
    }
}

private void liftRubbleAtLocation(String agName, double x, double y, Runnable markLifted) {
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    removePercept(agName, rubble);
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    addPercept(agName, holding);
    
    markLifted.run();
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

private void dropRubble(String agName, double x, double y, Runnable markDropped) {
    markDropped.run();
    
    Predicate holding = new Predicate("holding");
    holding.addTerm(new Predicate("rubble"));
    removePercept(agName, holding);
    
    Predicate rubble = new Predicate("rubble");
    rubble.addTerm(new NumberTermImpl(x));
    rubble.addTerm(new NumberTermImpl(y));
    addPercept(agName, rubble);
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

private static class RubbleInfo {
    final double x, y;
    final BooleanSupplier isLifted;
    final Runnable setLifted;
    
    RubbleInfo(double x, double y, BooleanSupplier isLifted, Runnable setLifted) {
        this.x = x;
        this.y = y;
        this.isLifted = isLifted;
        this.setLifted = setLifted;
    }
}

@FunctionalInterface
private interface BooleanSupplier {
    boolean get();
}