public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
    TreeSet<Predicate> percepts = new TreeSet<Predicate>();
    
    if (!AgName.equals("ag1")) {
        return percepts;
    }
    
    if (change_ag1) {
        processMovementConditions(percepts);
        processThrusterConditions(percepts);
    }
    
    change_ag1 = false;
    return percepts;
}

private void processMovementConditions(TreeSet<Predicate> percepts) {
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
        processAllPositions(percepts);
    }
}

private void processAllPositions(TreeSet<Predicate> percepts) {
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

private void processThrusterConditions(TreeSet<Predicate> percepts) {
    if (!testing_thrusters) {
        return;
    }
    
    boolean brokenX = random_bool_generator.nextBoolean();
    boolean tl1x = random_bool_generator.nextBoolean();
    
    addPerceptIfTrue(percepts, broken_x, brokenX);
    addPerceptIfTrue(percepts, thruster_line_1x, tl1x);
    
    if (allthrusters) {
        boolean brokenY = random_bool_generator.nextBoolean();
        boolean brokenZ = random_bool_generator.nextBoolean();
        boolean tl1y = random_bool_generator.nextBoolean();
        boolean tl1z = random_bool_generator.nextBoolean();
        
        addPerceptIfTrue(percepts, broken_y, brokenY);
        addPerceptIfTrue(percepts, broken_z, brokenZ);
        addPerceptIfTrue(percepts, thruster_line_1y, tl1y);
        addPerceptIfTrue(percepts, thruster_line_1z, tl1z);
    }
}

private void addPerceptIfTrue(TreeSet<Predicate> percepts, Predicate predicate, boolean condition) {
    if (condition) {
        percepts.add(predicate);
    }
}