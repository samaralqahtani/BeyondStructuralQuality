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
        addPositionPredicate(percepts, "middle", close_to_middle, plan_to_middle);
    }
    
    if (formation_square) {
        addPositionPredicate(percepts, "topleft", close_to_topleft, plan_to_topleft);
    }
    
    if (allpositions) {
        addAllPositions(percepts);
    }
}

private void addPositionPredicate(TreeSet<Predicate> percepts, String positionName, 
                                 Literal closePredicate, Literal planPredicate) {
    boolean planToPosition = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                   "Random ag1 get_close_to(" + positionName + ", " + planPredicate + "): " + planToPosition);
    boolean closeToPosition = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                   "Random ag1 close_to(" + positionName + "): " + closeToPosition);
    
    if (closeToPosition) {
        percepts.add(closePredicate);
    }
    if (planToPosition) {
        percepts.add(planPredicate);
    }
}

private void addAllPositions(TreeSet<Predicate> percepts) {
    if (formation_line) {
        addPositionPredicate(percepts, "left", close_to_left, plan_to_left);
        addPositionPredicate(percepts, "right", close_to_right, plan_to_right);
    }
    
    if (formation_square) {
        addPositionPredicate(percepts, "topright", close_to_topright, plan_to_topright);
        addPositionPredicate(percepts, "bottomright", close_to_bottomright, plan_to_bottomright);
        addPositionPredicate(percepts, "bottomleft", close_to_bottomleft, plan_to_bottomleft);
    }
}

private void handleThrusterTesting(TreeSet<Predicate> percepts) {
    if (!testing_thrusters) {
        return;
    }
    
    // Handle X thruster
    boolean brokenX = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 broken x: " + brokenX);
    if (brokenX) {
        percepts.add(broken_x);
    }
    
    boolean tl1x = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 thruster_line(x, 1): " + tl1x);
    if (tl1x) {
        percepts.add(thruster_line_1x);
    }
    
    if (allthrusters) {
        // Handle Y thruster
        boolean brokenY = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 broken y: " + brokenY);
        if (brokenY) {
            percepts.add(broken_y);
        }
        
        boolean tl1y = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 thruster_line(y, 1): " + tl1y);
        if (tl1y) {
            percepts.add(thruster_line_1y);
        }
        
        // Handle Z thruster
        boolean brokenZ = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 broken z: " + brokenZ);
        if (brokenZ) {
            percepts.add(broken_z);
        }
        
        boolean tl1z = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 thruster_line(z, 1): " + tl1z);
        if (tl1z) {
            percepts.add(thruster_line_1z);
        }
    }
}