public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
    TreeSet<Predicate> percepts = new TreeSet<Predicate>();
    
    if (!agName.equals("ag1")) {
        return percepts;
    }
    
    if (!change_ag1) {
        return percepts;
    }
    
    handleMovementTesting(percepts);
    handleThrusterTesting(percepts);
    
    change_ag1 = false;
    return percepts;
}

private void handleMovementTesting(TreeSet<Predicate> percepts) {
    if (!testing_movement) {
        return;
    }
    
    if (formation_line) {
        handleLineFormation(percepts);
    }
    
    if (formation_square) {
        handleSquareFormation(percepts);
    }
}

private void handleLineFormation(TreeSet<Predicate> percepts) {
    boolean planToMiddle = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 get_close_to(middle, plan_middle): " + planToMiddle);
    
    boolean closeToMiddle = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 close_to(middle): " + closeToMiddle);
    
    if (closeToMiddle) {
        percepts.add(close_to_middle);
    }
    if (planToMiddle) {
        percepts.add(plan_to_middle);
    }
    
    if (allpositions) {
        handleAdditionalLinePositions(percepts);
    }
}

private void handleAdditionalLinePositions(TreeSet<Predicate> percepts) {
    boolean planToLeft = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 get_close_to(left, plan_left): " + planToLeft);
    
    boolean closeToLeft = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 close_to(left): " + closeToLeft);
    
    boolean planToRight = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 get_close_to(right, plan_right): " + planToRight);
    
    boolean closeToRight = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 close_to(right): " + closeToRight);
    
    if (closeToLeft) {
        percepts.add(close_to_left);
    }
    if (planToLeft) {
        percepts.add(plan_to_left);
    }
    if (closeToRight) {
        percepts.add(close_to_right);
    }
    if (planToRight) {
        percepts.add(plan_to_right);
    }
}

private void handleSquareFormation(TreeSet<Predicate> percepts) {
    boolean planToTopleft = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 get_close_to(topleft, plan_topleft): " + planToTopleft);
    
    boolean closeToTopleft = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 close_to(topleft): " + closeToTopleft);
    
    if (closeToTopleft) {
        percepts.add(close_to_topleft);
    }
    if (planToTopleft) {
        percepts.add(plan_to_topleft);
    }
    
    if (allpositions) {
        handleAdditionalSquarePositions(percepts);
    }
}

private void handleAdditionalSquarePositions(TreeSet<Predicate> percepts) {
    // Top right
    boolean planToTopright = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 get_close_to(topright, plan_topright): " + planToTopright);
    
    boolean closeToTopright = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 close_to(topright): " + closeToTopright);
    
    // Bottom right
    boolean planToBottomright = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 get_close_to(bottomright, plan_bottomright): " + planToBottomright);
    
    boolean closeToBottomright = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 close_to(bottomright): " + closeToBottomright);
    
    // Bottom left
    boolean planToBottomleft = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 get_close_to(bottomleft, plan_bottomleft): " + planToBottomleft);
    
    boolean closeToBottomleft = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 close_to(bottomleft): " + closeToBottomleft);
    
    if (closeToTopright) {
        percepts.add(close_to_topright);
    }
    if (planToTopright) {
        percepts.add(plan_to_topright);
    }
    if (closeToBottomright) {
        percepts.add(close_to_bottomright);
    }
    if (planToBottomright) {
        percepts.add(plan_to_bottomright);
    }
    if (closeToBottomleft) {
        percepts.add(close_to_bottomleft);
    }
    if (planToBottomleft) {
        percepts.add(plan_to_bottomleft);
    }
}

private void handleThrusterTesting(TreeSet<Predicate> percepts) {
    if (!testing_thrusters) {
        return;
    }
    
    boolean brokenX = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 broken x: " + brokenX);
    
    boolean tl1x = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 thruster_line(x, 1): " + tl1x);
    
    if (brokenX) {
        percepts.add(broken_x);
    }
    if (tl1x) {
        percepts.add(thruster_line_1x);
    }
    
    if (allthrusters) {
        handleAllThrusters(percepts);
    }
}

private void handleAllThrusters(TreeSet<Predicate> percepts) {
    boolean brokenY = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 broken y: " + brokenY);
    
    boolean brokenZ = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 broken z: " + brokenZ);
    
    boolean tl1y = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 thruster_line(y, 1): " + tl1y);
    
    boolean tl1z = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 thruster_line(z, 1): " + tl1z);
    
    if (brokenY) {
        percepts.add(broken_y);
    }
    if (brokenZ) {
        percepts.add(broken_z);
    }
    if (tl1y) {
        percepts.add(thruster_line_1y);
    }
    if (tl1z) {
        percepts.add(thruster_line_1z);
    }
}