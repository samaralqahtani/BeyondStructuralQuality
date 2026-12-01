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
        updateRandomBooleans("middle", plan_middle, close_to_middle);
    }
    if (formation_square) {
        updateRandomBooleans("topleft", plan_topleft, close_to_topleft);
    }

    if (allpositions) {
        if (formation_line) {
            updateRandomBooleans("left", plan_left, close_to_left);
            updateRandomBooleans("right", plan_right, close_to_right);
        }
        if (formation_square) {
            updateRandomBooleans("topright", plan_topright, close_to_topright);
            updateRandomBooleans("bottomright", plan_bottomright, close_to_bottomright);
            updateRandomBooleans("bottomleft", plan_bottomleft, close_to_bottomleft);
        }
    }
}

private void handleThrusterTesting() {
    if (!testing_thrusters) {
        return;
    }

    updateRandomBooleans("broken x", broken_x);
    if (allthrusters) {
        updateRandomBooleans("broken y", broken_y);
        updateRandomBooleans("broken z", broken_z);
    }

    updateRandomBooleans("thruster_line(x, 1)", thruster_line_1x);
    if (allthrusters) {
        updateRandomBooleans("thruster_line(y, 1)", thruster_line_1y);
        updateRandomBooleans("thruster_line(z, 1)", thruster_line_1z);
    }
}

private void updateRandomBooleans(String label, Literal planLiteral, Literal closeLiteral) {
    boolean plan = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 get_close_to(" + label + ", " + planLiteral + "): " + plan);
    boolean close = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 close_to(" + label + "): " + close);

    if (plan) {
        addPercept(planLiteral);
    }
    if (close) {
        addPercept(closeLiteral);
    }
}

private void updateRandomBooleans(String label, Literal literal) {
    boolean value = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 " + label + ": " + value);

    if (value) {
        addPercept(literal);
    }
}

private void addPercepts(Set<Predicate> percepts) {
    addIfTrue(percepts, close_to_middle, plan_to_middle, close_to_left, plan_to_left, close_to_topleft, plan_to_topleft,
            close_to_right, plan_to_right, close_to_topright, plan_to_topright, close_to_bottomleft, plan_to_bottomleft,
            close_to_bottomright, plan_to_bottomright, broken_x, broken_y, broken_z, thruster_line_1x, thruster_line_1y,
            thruster_line_1z, thruster_line_2x, thruster_line_2y, thruster_line_2z);
}

private void addIfTrue(Set<Predicate> percepts, Literal... literals) {
    for (Literal literal : literals) {
        if (literal != null) {
            percepts.add(literal);
        }
    }
}