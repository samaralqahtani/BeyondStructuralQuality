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
    boolean[] positionFlags = initializePositionFlags();
    boolean[] formationFlags = initializeFormationFlags();

    if (testing_movement) {
        handleAg1Movement(positionFlags, formationFlags);
    }

    if (changing_formations) {
        handleAg1FormationChange(formationFlags);
    }

    addAg1Messages(messages, positionFlags, formationFlags);
}

private boolean[] initializePositionFlags() {
    return new boolean[8]; // [middle, left, right, topleft, topright, bottomleft, bottomright, none]
}

private boolean[] initializeFormationFlags() {
    return new boolean[4]; // [startLine, startSquare, dropLine, dropSquare]
}

private void handleAg1Movement(boolean[] positionFlags, boolean[] formationFlags) {
    if (requesting_positions) {
        handleAg1PositionRequests(positionFlags);
    }
    if (requesting_formation) {
        formationFlags[0] = random_bool_generator.nextBoolean(); // startLine
        logFormationRequest("line", formationFlags[0]);
        formationFlags[1] = random_bool_generator.nextBoolean(); // startSquare
    }
}

private void handleAg1PositionRequests(boolean[] positionFlags) {
    if (formation_line) {
        positionFlags[0] = random_bool_generator.nextBoolean(); // middle
        logPositionRequest("middle", positionFlags[0]);
        if (allpositions) {
            positionFlags[1] = random_bool_generator.nextBoolean(); // left
            logPositionRequest("left", positionFlags[1]);
            positionFlags[2] = random_bool_generator.nextBoolean(); // right
            logPositionRequest("right", positionFlags[2]);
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

private void handleAg1FormationChange(boolean[] formationFlags) {
    formationFlags[2] = random_bool_generator.nextBoolean(); // dropLine
    logFormationDrop("line", formationFlags[2]);
    formationFlags[3] = random_bool_generator.nextBoolean(); // dropSquare
    logFormationDrop("square", formationFlags[3]);
}

private void addAg1Messages(Set<Message> messages, boolean[] positionFlags, boolean[] formationFlags) {
    if (formationFlags[0]) messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    if (formationFlags[1]) messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
    if (formationFlags[2]) messages.add(new Message(2, "aglead", "ag1", drop_line));
    if (formationFlags[3]) messages.add(new Message(2, "aglead", "ag1", drop_square));

    Literal[] positions = {middle_pos, left_pos, right_pos, topleft_pos, topright_pos, bottomleft_pos, bottomright_pos, none_pos};
    for (int i = 0; i < positionFlags.length; i++) {
        if (positionFlags[i]) {
            messages.add(new Message(1, "aglead", "ag1", positions[i]));
        }
    }
}

private void processAgLeadMessages(Set<Message> messages) {
    boolean[] maintenanceFlags = initializeMaintenanceFlags();
    boolean[] brokenFlags = initializeBrokenFlags();
    boolean[] sendPositionFlags = initializeSendPositionFlags();

    handleAgLeadMaintenance(maintenanceFlags);
    handleAgLeadThrusters(brokenFlags);
    handleAgLeadPositionRequests(sendPositionFlags);

    addAgLeadMessages(messages, maintenanceFlags, brokenFlags, sendPositionFlags);
}

private boolean[] initializeMaintenanceFlags() {
    return new boolean[4]; // [ag1Maintain, ag2Maintain, ag3Maintain, ag4Maintain]
}

private boolean[] initializeBrokenFlags() {
    return new boolean[4]; // [ag1Broken, ag2Broken, ag3Broken, ag4Broken]
}

private boolean[] initializeSendPositionFlags() {
    return new boolean[4]; // [ag1SendPos, ag2SendPos, ag3SendPos, ag4SendPos]
}

private void handleAgLeadMaintenance(boolean[] maintenanceFlags) {
    for (int i = 0; i < maintenanceFlags.length; i++) {
        maintenanceFlags[i] = random_bool_generator.nextBoolean();
        logMaintenance("ag" + (i + 1), maintenanceFlags[i]);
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

private void handleAgLeadPositionRequests(boolean[] sendPositionFlags) {
    if (requesting_positions) {
        for (int i = 0; i < sendPositionFlags.length; i++) {
            sendPositionFlags[i] = random_bool_generator.nextBoolean();
            logPositionRequest("ag" + (i + 1), sendPositionFlags[i]);
        }
    }
}

private void addAgLeadMessages(Set<Message> messages, boolean[] maintenanceFlags, boolean[] brokenFlags, boolean[] sendPositionFlags) {
    Literal[] maintenanceLiterals = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};
    Literal[] brokenLiterals = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};
    Literal[] sendPositionLiterals = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};

    for (int i = 0; i < maintenanceFlags.length; i++) {
        if (maintenanceFlags[i]) messages.add(new Message(1, "ag" + (i + 1), "aglead", maintenanceLiterals[i]));
        if (brokenFlags[i]) messages.add(new Message(1, "ag" + (i + 1), "aglead", brokenLiterals[i]));
        if (sendPositionFlags[i]) messages.add(new Message(2, "ag" + (i + 1), "aglead", sendPositionLiterals[i]));
    }
}

private void logFormationRequest(String formation, boolean result) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 assume_formation(" + formation + "): " + result);
}

private void logFormationDrop(String formation, boolean result) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(" + formation + "): " + result);
}

private void logPositionRequest(String position, boolean result) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(" + position + "): " + result);
}

private void logMaintenance(String agent, boolean result) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random aglead maintaining(" + agent + "): " + result);
}