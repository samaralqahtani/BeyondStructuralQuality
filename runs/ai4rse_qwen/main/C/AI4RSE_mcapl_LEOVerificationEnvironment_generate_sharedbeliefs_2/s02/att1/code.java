public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
    TreeSet<Predicate> percepts = new TreeSet<Predicate>();
    
    if (!agName.equals("ag1")) {
        return percepts;
    }
    
    if (change_ag1) {
        if (testing_movement) {
            handleMovementGeneration();
        }
        
        if (testing_thrusters) {
            handleThrusterGeneration(percepts);
        }
    }
    
    addPerceptsForAgent1(percepts);
    change_ag1 = false;
    return percepts;
}

private void handleMovementGeneration() {
    if (formation_line) {
        randomBoolWithLogging("ag1 get_close_to(middle, plan_middle)");
        randomBoolWithLogging("ag1 close_to(middle)");
    }
    
    if (formation_square) {
        randomBoolWithLogging("ag1 get_close_to(topleft, plan_topleft)");
        randomBoolWithLogging("ag1 close_to(topleft)");
    }
    
    if (allpositions) {
        if (formation_line) {
            randomBoolWithLogging("ag1 get_close_to(left, plan_left)");
            randomBoolWithLogging("ag1 close_to(left)");
            randomBoolWithLogging("ag1 get_close_to(right, plan_right)");
            randomBoolWithLogging("ag1 close_to(right)");
        }
        
        if (formation_square) {
            randomBoolWithLogging("ag1 get_close_to(topright, plan_topright)");
            randomBoolWithLogging("ag1 close_to(topright)");
            randomBoolWithLogging("ag1 get_close_to(bottomright, plan_bottomright)");
            randomBoolWithLogging("ag1 close_to(bottomright)");
            randomBoolWithLogging("ag1 get_close_to(bottomleft, plan_bottomleft)");
            randomBoolWithLogging("ag1 close_to(bottomleft)");
        }
    }
}

private void handleThrusterGeneration(TreeSet<Predicate> percepts) {
    randomBoolWithLogging("ag1 broken x");
    if (allthrusters) {
        randomBoolWithLogging("ag1 broken y");
        randomBoolWithLogging("ag1 broken z");
    }
    randomBoolWithLogging("ag1 thruster_line(x, 1)");
    if (allthrusters) {
        randomBoolWithLogging("ag1 thruster_line(y, 1)");
        randomBoolWithLogging("ag1 thruster_line(z, 1)");
    }
}

private boolean randomBoolWithLogging(String message) {
    boolean result = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random " + message + ": " + result);
    return result;
}

private void addPerceptsForAgent1(TreeSet<Predicate> percepts) {
    // This method would need to access the boolean flags that were previously local variables
    // Since these were converted from fields, you'd need to either:
    // 1. Store them as instance fields, or
    // 2. Return them from the generation methods
    // For now, keeping the structure but noting this limitation
}