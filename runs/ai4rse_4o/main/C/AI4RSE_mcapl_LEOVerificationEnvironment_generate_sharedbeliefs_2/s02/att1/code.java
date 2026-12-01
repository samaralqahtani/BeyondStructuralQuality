public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
    TreeSet<Predicate> percepts = new TreeSet<>();
    if (!agName.equals("ag1")) {
        return percepts;
    }

    if (change_ag1) {
        handleMovementTesting(percepts);
        handleThrusterTesting(percepts);
        change_ag1 = false;
    }

    return percepts;
}

private void handleMovementTesting(Set<Predicate> percepts) {
    if (!testing_movement) {
        return;
    }

    if (formation_line) {
        processFormation(percepts, "middle", close_to_middle, plan_to_middle);
    }
    if (formation_square) {
        processFormation(percepts, "topleft", close_to_topleft, plan_to_topleft);
    }

    if (allpositions) {
        if (formation_line) {
            processFormation(percepts, "left", close_to_left, plan_to_left);
            processFormation(percepts, "right", close_to_right, plan_to_right);
        }
        if (formation_square) {
            processFormation(percepts, "topright", close_to_topright, plan_to_topright);
            processFormation(percepts, "bottomright", close_to_bottomright, plan_to_bottomright);
            processFormation(percepts, "bottomleft", close_to_bottomleft, plan_to_bottomleft);
        }
    }
}

private void processFormation(Set<Predicate> percepts, String position, Literal closeLiteral, Literal planLiteral) {
    boolean close = random_bool_generator.nextBoolean();
    boolean plan = random_bool_generator.nextBoolean();

    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        String.format("Random ag1 get_close_to(%s, plan_%s): %b", position, position, plan));
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        String.format("Random ag1 close_to(%s): %b", position, close));

    if (close) {
        percepts.add(closeLiteral);
    }
    if (plan) {
        percepts.add(planLiteral);
    }
}

private void handleThrusterTesting(Set<Predicate> percepts) {
    if (!testing_thrusters) {
        return;
    }

    processThruster(percepts, "x", broken_x, thruster_line_1x, thruster_line_2x);
    if (allthrusters) {
        processThruster(percepts, "y", broken_y, thruster_line_1y, thruster_line_2y);
        processThruster(percepts, "z", broken_z, thruster_line_1z, thruster_line_2z);
    }
}

private void processThruster(Set<Predicate> percepts, String axis, Literal brokenLiteral, 
                              Literal line1Literal, Literal line2Literal) {
    boolean broken = random_bool_generator.nextBoolean();
    boolean line1 = random_bool_generator.nextBoolean();
    boolean line2 = random_bool_generator.nextBoolean();

    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        String.format("Random ag1 broken %s: %b", axis, broken));
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        String.format("Random ag1 thruster_line(%s, 1): %b", axis, line1));
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        String.format("Random ag1 thruster_line(%s, 2): %b", axis, line2));

    if (broken) {
        percepts.add(brokenLiteral);
    }
    if (line1) {
        percepts.add(line1Literal);
    }
    if (line2) {
        percepts.add(line2Literal);
    }
}