public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
    Set<Predicate> percepts = new TreeSet<Predicate>();

    if (!"ag1".equals(AgName)) {
        return percepts;
    }

    if (change_ag1) {
        generateMovementPercepts(percepts);
        generateThrusterPercepts(percepts);
    }

    change_ag1 = false;
    return percepts;
}

private void generateMovementPercepts(Set<Predicate> percepts) {
    if (!testing_movement) {
        return;
    }

    if (formation_line) {
        samplePosition(percepts, "middle", "plan_middle",
                plan_to_middle, close_to_middle);
    }

    if (formation_square) {
        samplePosition(percepts, "topleft", "plan_topleft",
                plan_to_topleft, close_to_topleft);
    }

    if (!allpositions) {
        return;
    }

    if (formation_line) {
        samplePosition(percepts, "left", "plan_left",
                plan_to_left, close_to_left);
        samplePosition(percepts, "right", "plan_right",
                plan_to_right, close_to_right);
    }

    if (formation_square) {
        samplePosition(percepts, "topright", "plan_topright",
                plan_to_topright, close_to_topright);
        samplePosition(percepts, "bottomright", "plan_bottomright",
                plan_to_bottomright, close_to_bottomright);
        samplePosition(percepts, "bottomleft", "plan_bottomleft",
                plan_to_bottomleft, close_to_bottomleft);
    }
}

private void generateThrusterPercepts(Set<Predicate> percepts) {
    if (!testing_thrusters) {
        return;
    }

    samplePercept(percepts, broken_x, "Random ag1 broken x");

    if (allthrusters) {
        samplePercept(percepts, broken_y, "Random ag1 broken y");
        samplePercept(percepts, broken_z, "Random ag1 broken z");
    }

    samplePercept(percepts, thruster_line_1x,
            "Random ag1 thruster_line(x, 1)");

    if (allthrusters) {
        samplePercept(percepts, thruster_line_1y,
                "Random ag1 thruster_line(y, 1)");
        samplePercept(percepts, thruster_line_1z,
                "Random ag1 thruster_line(z, 1)");
    }
}

private void samplePosition(
        Set<Predicate> percepts,
        String position,
        String planName,
        Predicate planPercept,
        Predicate closePercept) {

    samplePercept(
            percepts,
            planPercept,
            "Random ag1 get_close_to(" + position + ", " + planName + ")");

    samplePercept(
            percepts,
            closePercept,
            "Random ag1 close_to(" + position + ")");
}

private void samplePercept(
        Set<Predicate> percepts,
        Predicate percept,
        String logMessage) {

    boolean selected = random_bool_generator.nextBoolean();

    AJPFLogger.info(
            "eass.verification.leo.LEOVerificationEnvironment",
            logMessage + ": " + selected);

    if (selected) {
        percepts.add(percept);
    }
}