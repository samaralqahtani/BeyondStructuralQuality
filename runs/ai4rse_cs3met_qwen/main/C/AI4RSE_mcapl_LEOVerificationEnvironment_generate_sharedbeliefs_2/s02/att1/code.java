public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
    TreeSet<Predicate> percepts = new TreeSet<Predicate>();
    
    if (!agName.equals("ag1")) {
        return percepts;
    }
    
    if (change_ag1) {
        handleMovementTesting(percepts);
        handleThrusterTesting(percepts);
    }
    
    change_ag1 = false;
    return percepts;
}

private void handleMovementTesting(TreeSet<Predicate> percepts) {
    if (!testing_movement) {
        return;
    }
    
    if (formation_line) {
        addPositionPercepts(percepts, "middle", close_to_middle, plan_to_middle);
    }
    
    if (formation_square) {
        addPositionPercepts(percepts, "topleft", close_to_topleft, plan_to_topleft);
    }
    
    if (allpositions) {
        handleAllPositions(percepts);
    }
}

private void handleAllPositions(TreeSet<Predicate> percepts) {
    if (formation_line) {
        addPositionPercepts(percepts, "left", close_to_left, plan_to_left);
        addPositionPercepts(percepts, "right", close_to_right, plan_to_right);
    }
    
    if (formation_square) {
        addPositionPercepts(percepts, "topright", close_to_topright, plan_to_topright);
        addPositionPercepts(percepts, "bottomright", close_to_bottomright, plan_to_bottomright);
        addPositionPercepts(percepts, "bottomleft", close_to_bottomleft, plan_to_bottomleft);
    }
}

private void addPositionPercepts(TreeSet<Predicate> percepts, String positionName, 
                                Literal closeLiteral, Literal planLiteral) {
    boolean planToPosition = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                   "Random ag1 get_close_to(" + positionName + ", plan_" + positionName + "): " + planToPosition);
    
    boolean closeToPosition = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                   "Random ag1 close_to(" + positionName + "): " + closeToPosition);
    
    if (closeToPosition) {
        percepts.add(closeLiteral);
    }
    if (planToPosition) {
        percepts.add(planLiteral);
    }
}

private void handleThrusterTesting(TreeSet<Predicate> percepts) {
    if (!testing_thrusters) {
        return;
    }
    
    boolean brokenX = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 broken x: " + brokenX);
    if (brokenX) {
        percepts.add(broken_x);
    }
    
    if (allthrusters) {
        addThrusterFailure(percepts, "y");
        addThrusterFailure(percepts, "z");
    }
    
    addThrusterLine(percepts, "x", 1);
    if (allthrusters) {
        addThrusterLine(percepts, "y", 1);
        addThrusterLine(percepts, "z", 1);
    }
}

private void addThrusterFailure(TreeSet<Predicate> percepts, String axis) {
    boolean broken = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 broken " + axis + ": " + broken);
    if (broken) {
        switch (axis) {
            case "y": percepts.add(broken_y); break;
            case "z": percepts.add(broken_z); break;
        }
    }
}

private void addThrusterLine(TreeSet<Predicate> percepts, String axis, int number) {
    boolean active = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                   "Random ag1 thruster_line(" + axis + ", " + number + "): " + active);
    
    if (active) {
        switch (axis + number) {
            case "x1": percepts.add(thruster_line_1x); break;
            case "y1": percepts.add(thruster_line_1y); break;
            case "z1": percepts.add(thruster_line_1z); break;
            case "x2": percepts.add(thruster_line_2x); break;
            case "y2": percepts.add(thruster_line_2y); break;
            case "z2": percepts.add(thruster_line_2z); break;
        }
    }
}