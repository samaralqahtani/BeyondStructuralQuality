public Set<Predicate> generateSharedBeliefs(String agName, Action act) {
    TreeSet<Predicate> percepts = new TreeSet<>();

    if (!"ag1".equals(agName)) {
        return percepts;
    }

    if (change_ag1) {
        if (testing_movement) {
            handleMovement();
        }
        if (testing_thrusters) {
            handleThrusters();
        }
    }

    collectPercepts(percepts);
    change_ag1 = false;

    return percepts;
}

private void handleMovement() {
    if (formation_line) {
        updatePositionStates("middle");
    }
    if (formation_square) {
        updatePositionStates("topleft");
    }
    if (allpositions) {
        if (formation_line) {
            updatePositionStates("left", "right");
        }
        if (formation_square) {
            updatePositionStates("topright", "bottomright", "bottomleft");
        }
    }
}

private void handleThrusters() {
    updateThrusterStates("x", 1);
    if (allthrusters) {
        updateThrusterStates("y", 1, "z", 1);
    }
    updateBrokenStates("x");
    if (allthrusters) {
        updateBrokenStates("y", "z");
    }
}

private void updatePositionStates(String... positions) {
    for (String position : positions) {
        boolean planTo = random_bool_generator.nextBoolean();
        logState("get_close_to(" + position + ", plan_" + position + ")", planTo);

        boolean closeTo = random_bool_generator.nextBoolean();
        logState("close_to(" + position + ")", closeTo);

        setPositionState(position, planTo, closeTo);
    }
}

private void updateThrusterStates(Object... args) {
    for (int i = 0; i < args.length; i += 2) {
        String axis = (String) args[i];
        int line = (int) args[i + 1];
        boolean state = random_bool_generator.nextBoolean();
        logState("thruster_line(" + axis + ", " + line + ")", state);
        setThrusterState(axis, line, state);
    }
}

private void updateBrokenStates(String... axes) {
    for (String axis : axes) {
        boolean state = random_bool_generator.nextBoolean();
        logState("broken " + axis, state);
        setBrokenState(axis, state);
    }
}

private void logState(String message, boolean state) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 " + message + ": " + state);
}

private void setPositionState(String position, boolean planTo, boolean closeTo) {
    switch (position) {
        case "middle" -> {
            ag1_plan_to_middle = planTo;
            ag1_close_to_middle = closeTo;
        }
        case "left" -> {
            ag1_plan_to_left = planTo;
            ag1_close_to_left = closeTo;
        }
        case "right" -> {
            ag1_plan_to_right = planTo;
            ag1_close_to_right = closeTo;
        }
        case "topleft" -> {
            ag1_plan_to_topleft = planTo;
            ag1_close_to_topleft = closeTo;
        }
        case "topright" -> {
            ag1_plan_to_topright = planTo;
            ag1_close_to_topright = closeTo;
        }
        case "bottomleft" -> {
            ag1_plan_to_bottomleft = planTo;
            ag1_close_to_bottomleft = closeTo;
        }
        case "bottomright" -> {
            ag1_plan_to_bottomright = planTo;
            ag1_close_to_bottomright = closeTo;
        }
        default -> throw new IllegalArgumentException("Invalid position: " + position);
    }
}

private void setThrusterState(String axis, int line, boolean state) {
    switch (axis) {
        case "x" -> {
            if (line == 1) ag1_tl_1x = state;
            else if (line == 2) ag1_tl_2x = state;
        }
        case "y" -> {
            if (line == 1) ag1_tl_1y = state;
            else if (line == 2) ag1_tl_2y = state;
        }
        case "z" -> {
            if (line == 1) ag1_tl_1z = state;
            else if (line == 2) ag1_tl_2z = state;
        }
        default -> throw new IllegalArgumentException("Invalid axis: " + axis);
    }
}

private void setBrokenState(String axis, boolean state) {
    switch (axis) {
        case "x" -> ag1_broken_x = state;
        case "y" -> ag1_broken_y = state;
        case "z" -> ag1_broken_z = state;
        default -> throw new IllegalArgumentException("Invalid axis: " + axis);
    }
}

private void collectPercepts(Set<Predicate> percepts) {
    addPercept(percepts, ag1_close_to_middle, close_to_middle);
    addPercept(percepts, ag1_plan_to_middle, plan_to_middle);
    addPercept(percepts, ag1_close_to_left, close_to_left);
    addPercept(percepts, ag1_plan_to_left, plan_to_left);
    addPercept(percepts, ag1_close_to_topleft, close_to_topleft);
    addPercept(percepts, ag1_plan_to_topleft, plan_to_topleft);
    addPercept(percepts, ag1_close_to_right, close_to_right);
    addPercept(percepts, ag1_plan_to_right, plan_to_right);
    addPercept(percepts, ag1_close_to_topright, close_to_topright);
    addPercept(percepts, ag1_plan_to_topright, plan_to_topright);
    addPercept(percepts, ag1_close_to_bottomleft, close_to_bottomleft);
    addPercept(percepts, ag1_plan_to_bottomleft, plan_to_bottomleft);
    addPercept(percepts, ag1_close_to_bottomright, close_to_bottomright);
    addPercept(percepts, ag1_plan_to_bottomright, plan_to_bottomright);
    addPercept(percepts, ag1_broken_x, broken_x);
    addPercept(percepts, ag1_broken_y, broken_y);
    addPercept(percepts, ag1_broken_z, broken_z);
    addPercept(percepts, ag1_tl_1x, thruster_line_1x);
    addPercept(percepts, ag1_tl_1y, thruster_line_1y);
    addPercept(percepts, ag1_tl_1z, thruster_line_1z);
    addPercept(percepts, ag1_tl_2x, thruster_line_2x);
    addPercept(percepts, ag1_tl_2y, thruster_line_2y);
    addPercept(percepts, ag1_tl_2z, thruster_line_2z);
}

private void addPercept(Set<Predicate> percepts, boolean condition, Predicate predicate) {
    if (condition) {
        percepts.add(predicate);
    }
}