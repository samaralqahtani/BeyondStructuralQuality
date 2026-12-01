public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
    TreeSet<Predicate> percepts = new TreeSet<Predicate>();
    
    if (!agName.equals("ag1") || !change_ag1) {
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
        addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_middle, plan_to_middle);
    }
    
    if (formation_square) {
        addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_topleft, plan_to_topleft);
    }
    
    if (allpositions) {
        handleAllPositions(percepts);
    }
}

private void handleAllPositions(TreeSet<Predicate> percepts) {
    if (formation_line) {
        addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_left, plan_to_left);
        addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_right, plan_to_right);
    }
    
    if (formation_square) {
        addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_topright, plan_to_topright);
        addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_bottomright, plan_to_bottomright);
        addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_bottomleft, plan_to_bottomleft);
    }
}

private void handleThrusterTesting(TreeSet<Predicate> percepts) {
    addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), broken_x, null);
    addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), thruster_line_1x, null);
    
    if (allthrusters) {
        addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), broken_y, null);
        addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), broken_z, null);
        addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), thruster_line_1y, null);
        addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), thruster_line_1z, null);
    }
}

private void addPerceptIfTrue(TreeSet<Predicate> percepts, boolean condition, Literal percept, Literal planPercept) {
    if (condition) {
        percepts.add(percept);
        if (planPercept != null) {
            percepts.add(planPercept);
        }
    }
}