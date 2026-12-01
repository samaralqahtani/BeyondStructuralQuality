public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();

    if (agName.equals("ag1") && change_message_ag1) {
        processAg1Messages(messages);
        change_message_ag1 = false;
    }

    if (agName.equals("aglead") && change_message_aglead) {
        processAgLeadMessages(messages);
        change_message_aglead = false;
    }

    return messages;
}

private void processAg1Messages(Set<Message> messages) {
    boolean[] positionFlags = initializeFlags(8); // [middle, left, right, topleft, topright, bottomleft, bottomright, none]
    boolean[] formationFlags = initializeFlags(4); // [startLine, startSquare, dropLine, dropSquare]

    if (testing_movement) {
        handleAg1Movement(positionFlags, formationFlags);
    }

    if (changing_formations) {
        handleFormationChange(formationFlags, "ag1");
    }

    addMessages(messages, positionFlags, formationFlags, "ag1", "aglead");
}

private void processAgLeadMessages(Set<Message> messages) {
    boolean[] maintenanceFlags = initializeFlags(4); // [ag1Maintain, ag2Maintain, ag3Maintain, ag4Maintain]
    boolean[] brokenFlags = initializeFlags(4); // [ag1Broken, ag2Broken, ag3Broken, ag4Broken]
    boolean[] sendPositionFlags = initializeFlags(4); // [ag1SendPos, ag2SendPos, ag3SendPos, ag4SendPos]

    handleAgLeadMaintenance(maintenanceFlags);
    handleAgLeadThrusters(brokenFlags);
    handlePositionRequests(sendPositionFlags, "aglead");

    addMessages(messages, maintenanceFlags, brokenFlags, sendPositionFlags, "aglead");
}

private boolean[] initializeFlags(int size) {
    return new boolean[size];
}

private void handleAg1Movement(boolean[] positionFlags, boolean[] formationFlags) {
    if (requesting_positions) {
        handlePositionRequests(positionFlags, "ag1");
    }
    if (requesting_formation) {
        formationFlags[0] = random_bool_generator.nextBoolean(); // startLine
        logAction("assume_formation(line)", "ag1", formationFlags[0]);
        formationFlags[1] = random_bool_generator.nextBoolean(); // startSquare
    }
}

private void handleFormationChange(boolean[] formationFlags, String agent) {
    formationFlags[2] = random_bool_generator.nextBoolean(); // dropLine
    logAction("drop_formation(line)", agent, formationFlags[2]);
    formationFlags[3] = random_bool_generator.nextBoolean(); // dropSquare
    logAction("drop_formation(square)", agent, formationFlags[3]);
}

private void handlePositionRequests(boolean[] positionFlags, String agent) {
    if (formation_line) {
        positionFlags[0] = random_bool_generator.nextBoolean(); // middle
        logAction("position(middle)", agent, positionFlags[0]);
        if (allpositions) {
            positionFlags[1] = random_bool_generator.nextBoolean(); // left
            logAction("position(left)", agent, positionFlags[1]);
            positionFlags[2] = random_bool_generator.nextBoolean(); // right
            logAction("position(right)", agent, positionFlags[2]);
        }
    }
    if (formation_square) {
        positionFlags[3] = random_bool_generator.nextBoolean(); // topleft
        if (allpositions) {
            positionFlags[4] = random_bool_generator.nextBoolean(); // topright
            positionFlags[5] = random_bool_generator.nextBoolean(); // bottomleft
            positionFlags[6] = random_bool_generator.nextBoolean(); // bottomright
        }
    }
}

private void handleAgLeadMaintenance(boolean[] maintenanceFlags) {
    for (int i = 0; i < maintenanceFlags.length; i++) {
        maintenanceFlags[i] = random_bool_generator.nextBoolean();
        logAction("maintaining(ag" + (i + 1) + ")", "aglead", maintenanceFlags[i]);
    }
}

private void handleAgLeadThrusters(boolean[] brokenFlags) {
    if (testing_thrusters) {
        brokenFlags[0] = random_bool_generator.nextBoolean(); // ag1Broken
        if (all_can_break) {
            for (int i = 1; i < brokenFlags.length; i++) {
                brokenFlags[i] = random_bool_generator.nextBoolean();
            }
        }
    }
}

private void addMessages(Set<Message> messages, boolean[] positionFlags, boolean[] formationFlags, String sender, String receiver) {
    Literal[] positions = {middle_pos, left_pos, right_pos, topleft_pos, topright_pos, bottomleft_pos, bottomright_pos, none_pos};
    Literal[] formations = {assuming_formation_line, assuming_formation_square, drop_line, drop_square};

    for (int i = 0; i < positionFlags.length; i++) {
        if (positionFlags[i]) {
            messages.add(new Message(1, receiver, sender, positions[i]));
        }
    }

    for (int i = 0; i < formationFlags.length; i++) {
        if (formationFlags[i]) {
            messages.add(new Message(i < 2 ? EASSAgent.PERFORM : 2, receiver, sender, formations[i]));
        }
    }
}

private void addMessages(Set<Message> messages, boolean[] maintenanceFlags, boolean[] brokenFlags, boolean[] sendPositionFlags, String receiver) {
    Literal[] maintenanceLiterals = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};
    Literal[] brokenLiterals = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};
    Literal[] sendPositionLiterals = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};

    for (int i = 0; i < maintenanceFlags.length; i++) {
        if (maintenanceFlags[i]) {
            messages.add(new Message(1, "ag" + (i + 1), receiver, maintenanceLiterals[i]));
        }
        if (brokenFlags[i]) {
            messages.add(new Message(1, "ag" + (i + 1), receiver, brokenLiterals[i]));
        }
        if (sendPositionFlags[i]) {
            messages.add(new Message(2, "ag" + (i + 1), receiver, sendPositionLiterals[i]));
        }
    }
}

private void logAction(String action, String agent, boolean result) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random " + agent + " " + action + ": " + result);
}