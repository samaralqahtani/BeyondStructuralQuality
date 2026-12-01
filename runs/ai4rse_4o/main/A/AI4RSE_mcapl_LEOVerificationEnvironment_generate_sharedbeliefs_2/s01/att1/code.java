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
        change_ag1 = false;
    }

    return percepts;
}

private void handleMovement(Set<Predicate> percepts) {
    if (formation_line) {
        updatePercepts(percepts, "middle", close_to_middle, plan_to_middle);
    }
    if (formation_square) {
        updatePercepts(percepts, "topleft", close_to_topleft, plan_to_topleft);
    }
    if (allpositions) {
        if (formation_line) {
            updatePercepts(percepts, "left", close_to_left, plan_to_left);
            updatePercepts(percepts, "right", close_to_right, plan_to_right);
        }
        if (formation_square) {
            updatePercepts(percepts, "topright", close_to_topright, plan_to_topright);
            updatePercepts(percepts, "bottomright", close_to_bottomright, plan_to_bottomright);
            updatePercepts(percepts, "bottomleft", close_to_bottomleft, plan_to_bottomleft);
        }
    }
}

private void handleThrusters(Set<Predicate> percepts) {
    updatePercepts(percepts, "broken x", broken_x, null);
    if (allthrusters) {
        updatePercepts(percepts, "broken y", broken_y, null);
        updatePercepts(percepts, "broken z", broken_z, null);
    }
    updatePercepts(percepts, "thruster_line(x, 1)", thruster_line_1x, null);
    if (allthrusters) {
        updatePercepts(percepts, "thruster_line(y, 1)", thruster_line_1y, null);
        updatePercepts(percepts, "thruster_line(z, 1)", thruster_line_1z, null);
    }
}

private void updatePercepts(Set<Predicate> percepts, String logMessage, Predicate closePredicate, Predicate planPredicate) {
    boolean close = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 close_to(" + logMessage + "): " + close);
    if (close) {
        percepts.add(closePredicate);
    }

    if (planPredicate != null) {
        boolean plan = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 get_close_to(" + logMessage + ", plan): " + plan);
        if (plan) {
            percepts.add(planPredicate);
        }
    }
}