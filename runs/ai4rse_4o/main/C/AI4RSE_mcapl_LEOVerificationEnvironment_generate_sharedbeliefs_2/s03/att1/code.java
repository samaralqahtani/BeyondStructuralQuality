public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
    TreeSet<Predicate> percepts = new TreeSet<>();
    if (!agName.equals("ag1")) {
        return percepts;
    }

    if (change_ag1) {
        if (testing_movement) {
            handleMovement(percepts);
        }
        if (testing_thrusters) {
            handleThrusters(percepts);
        }
        change_ag1 = false;
    }

    return percepts;
}

private void handleMovement(Set<Predicate> percepts) {
    if (formation_line) {
        addRandomPercept(percepts, "middle", close_to_middle, plan_to_middle);
    }
    if (formation_square) {
        addRandomPercept(percepts, "topleft", close_to_topleft, plan_to_topleft);
    }
    if (allpositions) {
        if (formation_line) {
            addRandomPercept(percepts, "left", close_to_left, plan_to_left);
            addRandomPercept(percepts, "right", close_to_right, plan_to_right);
        }
        if (formation_square) {
            addRandomPercept(percepts, "topright", close_to_topright, plan_to_topright);
            addRandomPercept(percepts, "bottomright", close_to_bottomright, plan_to_bottomright);
            addRandomPercept(percepts, "bottomleft", close_to_bottomleft, plan_to_bottomleft);
        }
    }
}

private void handleThrusters(Set<Predicate> percepts) {
    addRandomPercept(percepts, "broken x", broken_x);
    if (allthrusters) {
        addRandomPercept(percepts, "broken y", broken_y);
        addRandomPercept(percepts, "broken z", broken_z);
    }
    addRandomPercept(percepts, "thruster_line(x, 1)", thruster_line_1x);
    if (allthrusters) {
        addRandomPercept(percepts, "thruster_line(y, 1)", thruster_line_1y);
        addRandomPercept(percepts, "thruster_line(z, 1)", thruster_line_1z);
    }
}

private void addRandomPercept(Set<Predicate> percepts, String logMessage, Literal closeLiteral, Literal planLiteral) {
    boolean close = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 close_to(" + logMessage + "): " + close);
    if (close) {
        percepts.add(closeLiteral);
    }

    boolean plan = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 get_close_to(" + logMessage + ", plan_" + logMessage + "): " + plan);
    if (plan) {
        percepts.add(planLiteral);
    }
}

private void addRandomPercept(Set<Predicate> percepts, String logMessage, Literal literal) {
    boolean value = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 " + logMessage + ": " + value);
    if (value) {
        percepts.add(literal);
    }
}