public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
    TreeSet<Predicate> percepts = new TreeSet<>();
    if (!agName.equals("ag1")) {
        return percepts;
    }

    if (change_ag1) {
        handleMovementTesting();
        handleThrusterTesting();
        change_ag1 = false;
    }

    addPercepts(percepts);
    return percepts;
}

private void handleMovementTesting() {
    if (!testing_movement) {
        return;
    }

    if (formation_line) {
        updatePositionState("middle", plan_middle, close_to_middle);
    }

    if (formation_square) {
        updatePositionState("topleft", plan_topleft, close_to_topleft);
    }

    if (allpositions) {
        if (formation_line) {
            updatePositionState("left", plan_left, close_to_left);
            updatePositionState("right", plan_right, close_to_right);
        }
        if (formation_square) {
            updatePositionState("topright", plan_topright, close_to_topright);
            updatePositionState("bottomright", plan_bottomright, close_to_bottomright);
            updatePositionState("bottomleft", plan_bottomleft, close_to_bottomleft);
        }
    }
}

private void handleThrusterTesting() {
    if (!testing_thrusters) {
        return;
    }

    updateThrusterState("x", broken_x, thruster_line_1x);
    if (allthrusters) {
        updateThrusterState("y", broken_y, thruster_line_1y);
        updateThrusterState("z", broken_z, thruster_line_1z);
    }
}

private void updatePositionState(String position, Literal planLiteral, Literal closeLiteral) {
    boolean planState = random_bool_generator.nextBoolean();
    AJPFLogger.info(logname, "Random ag1 get_close_to(" + position + ", " + planLiteral + "): " + planState);
    setPerceptState(planLiteral, planState);

    boolean closeState = random_bool_generator.nextBoolean();
    AJPFLogger.info(logname, "Random ag1 close_to(" + position + "): " + closeState);
    setPerceptState(closeLiteral, closeState);
}

private void updateThrusterState(String axis, Literal brokenLiteral, Literal thrusterLineLiteral) {
    boolean brokenState = random_bool_generator.nextBoolean();
    AJPFLogger.info(logname, "Random ag1 broken " + axis + ": " + brokenState);
    setPerceptState(brokenLiteral, brokenState);

    boolean thrusterLineState = random_bool_generator.nextBoolean();
    AJPFLogger.info(logname, "Random ag1 thruster_line(" + axis + ", 1): " + thrusterLineState);
    setPerceptState(thrusterLineLiteral, thrusterLineState);
}

private void setPerceptState(Literal literal, boolean state) {
    if (state) {
        percepts.add(literal);
    }
}

private void addPercepts(Set<Predicate> percepts) {
    addPerceptIfTrue(percepts, close_to_middle, plan_to_middle);
    addPerceptIfTrue(percepts, close_to_left, plan_to_left);
    addPerceptIfTrue(percepts, close_to_topleft, plan_to_topleft);
    addPerceptIfTrue(percepts, close_to_right, plan_to_right);
    addPerceptIfTrue(percepts, close_to_topright, plan_to_topright);
    addPerceptIfTrue(percepts, close_to_bottomleft, plan_to_bottomleft);
    addPerceptIfTrue(percepts, close_to_bottomright, plan_to_bottomright);
    addPerceptIfTrue(percepts, broken_x, broken_y, broken_z);
    addPerceptIfTrue(percepts, thruster_line_1x, thruster_line_1y, thruster_line_1z);
    addPerceptIfTrue(percepts, thruster_line_2x, thruster_line_2y, thruster_line_2z);
}

private void addPerceptIfTrue(Set<Predicate> percepts, Literal... literals) {
    for (Literal literal : literals) {
        if (percepts.contains(literal)) {
            percepts.add(literal);
        }
    }
}