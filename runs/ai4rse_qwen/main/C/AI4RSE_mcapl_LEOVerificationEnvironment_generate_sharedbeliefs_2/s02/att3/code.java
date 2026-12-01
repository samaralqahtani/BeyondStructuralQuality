public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
    TreeSet<Predicate> percepts = new TreeSet<Predicate>();
    
    if (!agName.equals("ag1")) {
        return percepts;
    }
    
    if (change_ag1) {
        Agent1State state = generateAgent1State();
        addPerceptsFromState(percepts, state);
        change_ag1 = false;
    }
    
    return percepts;
}

private Agent1State generateAgent1State() {
    Agent1State state = new Agent1State();
    
    if (testing_movement) {
        generateMovementState(state);
    }
    
    if (testing_thrusters) {
        generateThrusterState(state);
    }
    
    return state;
}

private void generateMovementState(Agent1State state) {
    if (formation_line) {
        state.ag1_plan_to_middle = randomBoolWithLogging("ag1 get_close_to(middle, plan_middle)");
        state.ag1_close_to_middle = randomBoolWithLogging("ag1 close_to(middle)");
    }
    
    if (formation_square) {
        state.ag1_plan_to_topleft = randomBoolWithLogging("ag1 get_close_to(topleft, plan_topleft)");
        state.ag1_close_to_topleft = randomBoolWithLogging("ag1 close_to(topleft)");
    }
    
    if (allpositions) {
        if (formation_line) {
            state.ag1_plan_to_left = randomBoolWithLogging("ag1 get_close_to(left, plan_left)");
            state.ag1_close_to_left = randomBoolWithLogging("ag1 close_to(left)");
            state.ag1_plan_to_right = randomBoolWithLogging("ag1 get_close_to(right, plan_right)");
            state.ag1_close_to_right = randomBoolWithLogging("ag1 close_to(right)");
        }
        
        if (formation_square) {
            state.ag1_plan_to_topright = randomBoolWithLogging("ag1 get_close_to(topright, plan_topright)");
            state.ag1_close_to_topright = randomBoolWithLogging("ag1 close_to(topright)");
            state.ag1_plan_to_bottomright = randomBoolWithLogging("ag1 get_close_to(bottomright, plan_bottomright)");
            state.ag1_close_to_bottomright = randomBoolWithLogging("ag1 close_to(bottomright)");
            state.ag1_plan_to_bottomleft = randomBoolWithLogging("ag1 get_close_to(bottomleft, plan_bottomleft)");
            state.ag1_close_to_bottomleft = randomBoolWithLogging("ag1 close_to(bottomleft)");
        }
    }
}

private void generateThrusterState(Agent1State state) {
    state.ag1_broken_x = randomBoolWithLogging("ag1 broken x");
    
    if (allthrusters) {
        state.ag1_broken_y = randomBoolWithLogging("ag1 broken y");
        state.ag1_broken_z = randomBoolWithLogging("ag1 broken z");
    }
    
    state.ag1_tl_1x = randomBoolWithLogging("ag1 thruster_line(x, 1)");
    
    if (allthrusters) {
        state.ag1_tl_1y = randomBoolWithLogging("ag1 thruster_line(y, 1)");
        state.ag1_tl_1z = randomBoolWithLogging("ag1 thruster_line(z, 1)");
    }
}

private boolean randomBoolWithLogging(String message) {
    boolean result = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random " + message + ": " + result);
    return result;
}

private void addPerceptsFromState(TreeSet<Predicate> percepts, Agent1State state) {
    if (state.ag1_close_to_middle) percepts.add(close_to_middle);
    if (state.ag1_plan_to_middle) percepts.add(plan_to_middle);
    if (state.ag1_close_to_left) percepts.add(close_to_left);
    if (state.ag1_plan_to_left) percepts.add(plan_to_left);
    if (state.ag1_close_to_topleft) percepts.add(close_to_topleft);
    if (state.ag1_plan_to_topleft) percepts.add(plan_to_topleft);
    if (state.ag1_close_to_right) percepts.add(close_to_right);
    if (state.ag1_plan_to_right) percepts.add(plan_to_right);
    if (state.ag1_close_to_topright) percepts.add(close_to_topright);
    if (state.ag1_plan_to_topright) percepts.add(plan_to_topright);
    if (state.ag1_close_to_bottomleft) percepts.add(close_to_bottomleft);
    if (state.ag1_plan_to_bottomleft) percepts.add(plan_to_bottomleft);
    if (state.ag1_close_to_bottomright) percepts.add(close_to_bottomright);
    if (state.ag1_plan_to_bottomright) percepts.add(plan_to_bottomright);
    if (state.ag1_broken_x) percepts.add(broken_x);
    if (state.ag1_broken_y) percepts.add(broken_y);
    if (state.ag1_broken_z) percepts.add(broken_z);
    if (state.ag1_tl_1x) percepts.add(thruster_line_1x);
    if (state.ag1_tl_1y) percepts.add(thruster_line_1y);
    if (state.ag1_tl_1z) percepts.add(thruster_line_1z);
    if (state.ag1_tl_2x) percepts.add(thruster_line_2x);
    if (state.ag1_tl_2y) percepts.add(thruster_line_2y);
    if (state.ag1_tl_2z) percepts.add(thruster_line_2z);
}

private static class Agent1State {
    boolean ag1_close_to_middle = false;
    boolean ag1_plan_to_middle = false;
    boolean ag1_close_to_left = false;
    boolean ag1_plan_to_left = false;
    boolean ag1_close_to_right = false;
    boolean ag1_plan_to_right = false;
    boolean ag1_close_to_topleft = false;
    boolean ag1_plan_to_topleft = false;
    boolean ag1_close_to_topright = false;
    boolean ag1_plan_to_topright = false;
    boolean ag1_close_to_bottomleft = false;
    boolean ag1_plan_to_bottomleft = false;
    boolean ag1_close_to_bottomright = false;
    boolean ag1_plan_to_bottomright = false;
    boolean ag1_broken_x = false;
    boolean ag1_broken_y = false;
    boolean ag1_broken_z = false;
    boolean ag1_tl_1x = false;
    boolean ag1_tl_1y = false;
    boolean ag1_tl_1z = false;
    boolean ag1_tl_2x = false;
    boolean ag1_tl_2y = false;
    boolean ag1_tl_2z = false;
}