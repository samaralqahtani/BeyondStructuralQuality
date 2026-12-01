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
        addPositionPredicates(percepts, "middle", plan_to_middle, close_to_middle);
    }
    
    if (formation_square) {
        addPositionPredicates(percepts, "topleft", plan_to_topleft, close_to_topleft);
    }
    
    if (allpositions) {
        handleAllPositions(percepts);
    }
}

private void addPositionPredicates(TreeSet<Predicate> percepts, String positionName, 
                                   Literal planLiteral, Literal closeLiteral) {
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

private void handleAllPositions(TreeSet<Predicate> percepts) {
    if (formation_line) {
        addPositionPredicates(percepts, "left", plan_to_left, close_to_left);
        addPositionPredicates(percepts, "right", plan_to_right, close_to_right);
    }
    
    if (formation_square) {
        addPositionPredicates(percepts, "topright", plan_to_topright, close_to_topright);
        addPositionPredicates(percepts, "bottomright", plan_to_bottomright, close_to_bottomright);
        addPositionPredicates(percepts, "bottomleft", plan_to_bottomleft, close_to_bottomleft);
    }
}

private void handleThrusterTesting(TreeSet<Predicate> percepts) {
    if (!testing_thrusters) {
        return;
    }
    
    addThrusterPredicates(percepts);
}

private void addThrusterPredicates(TreeSet<Predicate> percepts) {
    boolean brokenX = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 broken x: " + brokenX);
    
    if (brokenX) {
        percepts.add(broken_x);
    }
    
    if (allthrusters) {
        boolean brokenY = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 broken y: " + brokenY);
        if (brokenY) {
            percepts.add(broken_y);
        }
        
        boolean brokenZ = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 broken z: " + brokenZ);
        if (brokenZ) {
            percepts.add(broken_z);
        }
    }
    
    addThrusterLinePredicates(percepts);
}

private void addThrusterLinePredicates(TreeSet<Predicate> percepts) {
    boolean tl1x = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 thruster_line(x, 1): " + tl1x);
    if (tl1x) {
        percepts.add(thruster_line_1x);
    }
    
    if (allthrusters) {
        boolean tl1y = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 thruster_line(y, 1): " + tl1y);
        if (tl1y) {
            percepts.add(thruster_line_1y);
        }
        
        boolean tl1z = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 thruster_line(z, 1): " + tl1z);
        if (tl1z) {
            percepts.add(thruster_line_1z);
        }
    }
}