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
        addPerceptIfTrue(percepts, close_to_middle, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, plan_to_middle, random_bool_generator.nextBoolean());
    }
    
    if (formation_square) {
        addPerceptIfTrue(percepts, close_to_topleft, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, plan_to_topleft, random_bool_generator.nextBoolean());
    }
    
    if (allpositions) {
        handleAllPositions(percepts);
    }
}

private void handleAllPositions(TreeSet<Predicate> percepts) {
    if (formation_line) {
        addPerceptIfTrue(percepts, close_to_left, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, plan_to_left, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, close_to_right, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, plan_to_right, random_bool_generator.nextBoolean());
    }
    
    if (formation_square) {
        addPerceptIfTrue(percepts, close_to_topright, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, plan_to_topright, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, close_to_bottomright, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, plan_to_bottomright, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, close_to_bottomleft, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, plan_to_bottomleft, random_bool_generator.nextBoolean());
    }
}

private void handleThrusterTesting(TreeSet<Predicate> percepts) {
    if (!testing_thrusters) {
        return;
    }
    
    addPerceptIfTrue(percepts, broken_x, random_bool_generator.nextBoolean());
    addPerceptIfTrue(percepts, thruster_line_1x, random_bool_generator.nextBoolean());
    
    if (allthrusters) {
        addPerceptIfTrue(percepts, broken_y, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, broken_z, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, thruster_line_1y, random_bool_generator.nextBoolean());
        addPerceptIfTrue(percepts, thruster_line_1z, random_bool_generator.nextBoolean());
    }
}

private void addPerceptIfTrue(TreeSet<Predicate> percepts, Predicate percept, boolean condition) {
    if (condition) {
        percepts.add(percept);
    }
}