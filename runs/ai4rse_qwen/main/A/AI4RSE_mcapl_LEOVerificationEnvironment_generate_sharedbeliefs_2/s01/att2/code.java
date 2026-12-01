public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
    TreeSet<Predicate> percepts = new TreeSet<Predicate>();
    
    if (!AgName.equals("ag1")) {
        return percepts;
    }
    
    if (!change_ag1) {
        return percepts;
    }
    
    if (testing_movement) {
        handleMovementTesting(percepts);
    }
    
    if (testing_thrusters) {
        handleThrusterTesting(percepts);
    }
    
    change_ag1 = false;
    return percepts;
}

private void handleMovementTesting(TreeSet<Predicate> percepts) {
    if (formation_line) {
        addMovementPercepts(percepts, "middle");
        if (allpositions) {
            addMovementPercepts(percepts, "left");
            addMovementPercepts(percepts, "right");
        }
    }
    
    if (formation_square) {
        addMovementPercepts(percepts, "topleft");
        if (allpositions) {
            addMovementPercepts(percepts, "topright");
            addMovementPercepts(percepts, "bottomleft");
            addMovementPercepts(percepts, "bottomright");
        }
    }
}

private void addMovementPercepts(TreeSet<Predicate> percepts, String position) {
    boolean planTo = random_bool_generator.nextBoolean();
    boolean closeTo = random_bool_generator.nextBoolean();
    
    logMovementInfo(position, planTo, closeTo);
    
    if (closeTo) {
        percepts.add(getClosePredicate(position));
    }
    if (planTo) {
        percepts.add(getPlanPredicate(position));
    }
}

private void logMovementInfo(String position, boolean planTo, boolean closeTo) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                   "Random ag1 get_close_to(" + position + ", plan_" + position + "): " + planTo);
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                   "Random ag1 close_to(" + position + "): " + closeTo);
}

private Predicate getClosePredicate(String position) {
    switch (position) {
        case "middle": return close_to_middle;
        case "left": return close_to_left;
        case "right": return close_to_right;
        case "topleft": return close_to_topleft;
        case "topright": return close_to_topright;
        case "bottomleft": return close_to_bottomleft;
        case "bottomright": return close_to_bottomright;
        default: return null;
    }
}

private Predicate getPlanPredicate(String position) {
    switch (position) {
        case "middle": return plan_to_middle;
        case "left": return plan_to_left;
        case "right": return plan_to_right;
        case "topleft": return plan_to_topleft;
        case "topright": return plan_to_topright;
        case "bottomleft": return plan_to_bottomleft;
        case "bottomright": return plan_to_bottomright;
        default: return null;
    }
}

private void handleThrusterTesting(TreeSet<Predicate> percepts) {
    addBasicThrusterPercepts(percepts);
    
    if (allthrusters) {
        addExtendedThrusterPercepts(percepts);
    }
}

private void addBasicThrusterPercepts(TreeSet<Predicate> percepts) {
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
}

private void addExtendedThrusterPercepts(TreeSet<Predicate> percepts) {
    boolean brokenY = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 broken y: " + brokenY);
    if (brokenY) {
        percepts.add(broken_y);
    }
    
    boolean brokenZ = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 broken z: " + brokenZ);
    if (brokenZ) {
        percepts.add(broken_z);
    }
    
    boolean tl1y = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 thruster_line(y, 1): " + tl1y);
    if (tl1y) {
        percepts.add(thruster_line_1y);
    }
    
    boolean tl1z = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 thruster_line(z, 1): " + tl1z);
    if (tl1z) {
        percepts.add(thruster_line_1z);
    }
}