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
    boolean[] flags = initializeAg1Flags();

    if (testing_movement) {
        handleAg1TestingMovement(flags);
    }

    if (changing_formations) {
        handleAg1FormationChange(flags);
    }

    addAg1Messages(messages, flags);
}

private boolean[] initializeAg1Flags() {
    return new boolean[12]; // Array to hold all boolean flags for ag1
}

private void handleAg1TestingMovement(boolean[] flags) {
    if (requesting_positions) {
        handleAg1PositionRequests(flags);
    }
    if (requesting_formation) {
        handleAg1FormationRequests(flags);
    }
}

private void handleAg1PositionRequests(boolean[] flags) {
    if (formation_line) {
        flags[0] = random_bool_generator.nextBoolean(); // send_middle
        logRandomFlag("Random ag1 position(middle): ", flags[0]);
        if (allpositions) {
            flags[1] = random_bool_generator.nextBoolean(); // send_left
            logRandomFlag("Random ag1 position(left): ", flags[1]);
            flags[2] = random_bool_generator.nextBoolean(); // send_right
            logRandomFlag("Random ag1 position(right): ", flags[2]);
        }
    }
    if (formation_square) {
        flags[3] = random_bool_generator.nextBoolean(); // send_topleft
        if (allpositions) {
            flags[4] = random_bool_generator.nextBoolean(); // send_topright
            flags[5] = random_bool_generator.nextBoolean(); // send_bottomleft
            flags[6] = random_bool_generator.nextBoolean(); // send_bottomright
        }
    }
}

private void handleAg1FormationRequests(boolean[] flags) {
    if (formation_line) {
        flags[7] = random_bool_generator.nextBoolean(); // send_start_line
        logRandomFlag("Random ag1 assume_formation(line): ", flags[7]);
    }
    if (formation_square) {
        flags[8] = random_bool_generator.nextBoolean(); // send_start_square
    }
}

private void handleAg1FormationChange(boolean[] flags) {
    flags[9] = random_bool_generator.nextBoolean(); // dropline
    logRandomFlag("Random ag1 drop_formation(line): ", flags[9]);
    flags[10] = random_bool_generator.nextBoolean(); // dropsquare
    logRandomFlag("Random ag1 drop_formation(square): ", flags[10]);
}

private void addAg1Messages(Set<Message> messages, boolean[] flags) {
    if (flags[7]) messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    if (flags[8]) messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
    if (flags[0]) messages.add(new Message(1, "aglead", "ag1", middle_pos));
    if (flags[1]) messages.add(new Message(1, "aglead", "ag1", left_pos));
    if (flags[2]) messages.add(new Message(1, "aglead", "ag1", right_pos));
    if (flags[3]) messages.add(new Message(1, "aglead", "ag1", topleft_pos));
    if (flags[4]) messages.add(new Message(1, "aglead", "ag1", topright_pos));
    if (flags[5]) messages.add(new Message(1, "aglead", "ag1", bottomleft_pos));
    if (flags[6]) messages.add(new Message(1, "aglead", "ag1", bottomright_pos));
    if (flags[9]) messages.add(new Message(2, "aglead", "ag1", drop_line));
    if (flags[10]) messages.add(new Message(2, "aglead", "ag1", drop_square));
}

private void processAgLeadMessages(Set<Message> messages) {
    boolean[] flags = initializeAgLeadFlags();

    handleAgLeadMaintenance(flags);
    handleAgLeadThrusterTesting(flags);
    handleAgLeadPositionRequests(flags);

    addAgLeadMessages(messages, flags);
}

private boolean[] initializeAgLeadFlags() {
    return new boolean[12]; // Array to hold all boolean flags for aglead
}

private void handleAgLeadMaintenance(boolean[] flags) {
    for (int i = 0; i < 4; i++) {
        flags[i] = random_bool_generator.nextBoolean(); // ag1maintain, ag2maintain, ...
        logRandomFlag("Random aglead maintaining(ag" + (i + 1) + "): ", flags[i]);
    }
}

private void handleAgLeadThrusterTesting(boolean[] flags) {
    if (testing_thrusters) {
        flags[4] = random_bool_generator.nextBoolean(); // ag1broken
        if (all_can_break) {
            for (int i = 5; i <= 7; i++) {
                flags[i] = random_bool_generator.nextBoolean(); // ag2broken, ag3broken, ...
            }
        }
    }
}

private void handleAgLeadPositionRequests(boolean[] flags) {
    if (requesting_positions) {
        for (int i = 8; i <= 11; i++) {
            flags[i] = random_bool_generator.nextBoolean(); // ag1_sendpos, ag2_sendpos, ...
            logRandomFlag("Random aglead send_position(ag" + (i - 7) + "): ", flags[i]);
        }
    }
}

private void addAgLeadMessages(Set<Message> messages, boolean[] flags) {
    if (flags[0]) messages.add(new Message(1, "ag1", "aglead", ag1_maintaining));
    if (flags[1]) messages.add(new Message(1, "ag2", "aglead", ag2_maintaining));
    if (flags[2]) messages.add(new Message(1, "ag3", "aglead", ag3_maintaining));
    if (flags[3]) messages.add(new Message(1, "ag4", "aglead", ag4_maintaining));
    if (flags[4]) messages.add(new Message(1, "ag1", "aglead", ag1_ab_broken));
    if (flags[5]) messages.add(new Message(1, "ag2", "aglead", ag2_ab_broken));
    if (flags[6]) messages.add(new Message(1, "ag3", "aglead", ag3_ab_broken));
    if (flags[7]) messages.add(new Message(1, "ag4", "aglead", ag4_ab_broken));
    if (flags[8]) messages.add(new Message(2, "ag1", "aglead", send_pos_ag1));
    if (flags[9]) messages.add(new Message(2, "ag2", "aglead", send_pos_ag2));
    if (flags[10]) messages.add(new Message(2, "ag3", "aglead", send_pos_ag3));
    if (flags[11]) messages.add(new Message(2, "ag4", "aglead", send_pos_ag4));
}

private void logRandomFlag(String message, boolean flag) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", message + flag);
}