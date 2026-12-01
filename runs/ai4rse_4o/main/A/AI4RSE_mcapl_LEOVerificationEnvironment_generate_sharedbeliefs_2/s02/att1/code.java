public Set<Predicate> generateSharedBeliefs(String agName, Action act) {
    TreeSet<Predicate> percepts = new TreeSet<>();

    if (!agName.equals("ag1")) {
        return percepts;
    }

    if (change_ag1) {
        if (testing_movement) {
            handleMovement(percepts);
        }

        if (testing_thrusters) {
            handleThrusters(percepts);
        }
    }

    addPercepts(percepts);

    change_ag1 = false;
    return percepts;
}

private void handleMovement(Set<Predicate> percepts) {
    if (formation_line) {
        updatePositionState("middle", percepts);
    }
    if (formation_square) {
        updatePositionState("topleft", percepts);
    }
    if (allpositions) {
        if (formation_line) {
            updatePositionState("left", percepts);
            updatePositionState("right", percepts);
        }
        if (formation_square) {
            updatePositionState("topright", percepts);
            updatePositionState("bottomright", percepts);
            updatePositionState("bottomleft", percepts);
        }
    }
}

private void handleThrusters(Set<Predicate> percepts) {
    ag1_broken_x = random_bool_generator.nextBoolean();
    logState("broken x", ag1_broken_x);

    if (allthrusters) {
        ag1_broken_y = random_bool_generator.nextBoolean();
        logState("broken y", ag1_broken_y);
        ag1_broken_z = random_bool_generator.nextBoolean();
        logState("broken z", ag1_broken_z);
    }

    ag1_tl_1x = random_bool_generator.nextBoolean();
    logState("thruster_line(x, 1)", ag1_tl_1x);

    if (allthrusters) {
        ag1_tl_1y = random_bool_generator.nextBoolean();
        logState("thruster_line(y, 1)", ag1_tl_1y);
        ag1_tl_1z = random_bool_generator.nextBoolean();
        logState("thruster_line(z, 1)", ag1_tl_1z);
    }
}

private void updatePositionState(String position, Set<Predicate> percepts) {
    boolean planToPosition = random_bool_generator.nextBoolean();
    logState("get_close_to(" + position + ", plan_" + position + ")", planToPosition);

    boolean closeToPosition = random_bool_generator.nextBoolean();
    logState("close_to(" + position + ")", closeToPosition);

    if (planToPosition) {
        percepts.add(getPlanPredicate(position));
    }
    if (closeToPosition) {
        percepts.add(getClosePredicate(position));
    }
}

private void logState(String message, boolean state) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 " + message + ": " + state);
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
        default: throw new IllegalArgumentException("Invalid position: " + position);
    }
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
        default: throw new IllegalArgumentException("Invalid position: " + position);
    }
}

private void addPercepts(Set<Predicate> percepts) {
    if (ag1_close_to_middle) percepts.add(close_to_middle);
    if (ag1_plan_to_middle) percepts.add(plan_to_middle);
    if (ag1_close_to_left) percepts.add(close_to_left);
    if (ag1_plan_to_left) percepts.add(plan_to_left);
    if (ag1_close_to_topleft) percepts.add(close_to_topleft);
    if (ag1_plan_to_topleft) percepts.add(plan_to_topleft);
    if (ag1_close_to_right) percepts.add(close_to_right);
    if (ag1_plan_to_right) percepts.add(plan_to_right);
    if (ag1_close_to_topright) percepts.add(close_to_topright);
    if (ag1_plan_to_topright) percepts.add(plan_to_topright);
    if (ag1_close_to_bottomleft) percepts.add(close_to_bottomleft);
    if (ag1_plan_to_bottomleft) percepts.add(plan_to_bottomleft);
    if (ag1_close_to_bottomright) percepts.add(close_to_bottomright);
    if (ag1_plan_to_bottomright) percepts.add(plan_to_bottomright);
    if (ag1_broken_x) percepts.add(broken_x);
    if (ag1_broken_y) percepts.add(broken_y);
    if (ag1_broken_z) percepts.add(broken_z);
    if (ag1_tl_1x) percepts.add(thruster_line_1x);
    if (ag1_tl_1y) percepts.add(thruster_line_1y);
    if (ag1_tl_1z) percepts.add(thruster_line_1z);
    if (ag1_tl_2x) percepts.add(thruster_line_2x);
    if (ag1_tl_2y) percepts.add(thruster_line_2y);
    if (ag1_tl_2z) percepts.add(thruster_line_2z);
}