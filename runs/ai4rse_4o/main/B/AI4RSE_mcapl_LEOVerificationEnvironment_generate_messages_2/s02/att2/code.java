public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();
    if (agName.equals("ag1") && change_message_ag1) {
        handleAg1Messages(messages);
        change_message_ag1 = false;
    } else if (agName.equals("aglead") && change_message_aglead) {
        handleAgLeadMessages(messages);
        change_message_aglead = false;
    }
    return messages;
}

private void handleAg1Messages(Set<Message> messages) {
    boolean[] positionFlags = initializePositionFlags();
    boolean[] formationFlags = initializeFormationFlags();

    if (testing_movement) {
        handlePositionRequests(positionFlags);
        handleFormationRequests(formationFlags);
    }

    if (changing_formations) {
        formationFlags[2] = random_bool_generator.nextBoolean(); // dropLine
        AJPFLogger.info(logname, "Random ag1 drop_formation(line): " + formationFlags[2]);
        formationFlags[3] = random_bool_generator.nextBoolean(); // dropSquare
        AJPFLogger.info(logname, "Random ag1 drop_formation(square): " + formationFlags[3]);
    }

    addAg1Messages(messages, positionFlags, formationFlags);
}

private void handleAgLeadMessages(Set<Message> messages) {
    boolean[] maintainFlags = new boolean[4];
    boolean[] brokenFlags = new boolean[4];
    boolean[] sendPosFlags = new boolean[4];

    for (int i = 0; i < 4; i++) {
        maintainFlags[i] = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random aglead maintaining(ag" + (i + 1) + "): " + maintainFlags[i]);
    }

    if (testing_thrusters) {
        brokenFlags[0] = random_bool_generator.nextBoolean();
        if (all_can_break) {
            for (int i = 1; i < 4; i++) {
                brokenFlags[i] = random_bool_generator.nextBoolean();
            }
        }
    }

    if (requesting_positions) {
        for (int i = 0; i < 4; i++) {
            sendPosFlags[i] = random_bool_generator.nextBoolean();
            AJPFLogger.info(logname, "Random aglead send_position(ag" + (i + 1) + "): " + sendPosFlags[i]);
        }
    }

    addAgLeadMessages(messages, maintainFlags, brokenFlags, sendPosFlags);
}

private boolean[] initializePositionFlags() {
    return new boolean[9]; // [middle, left, right, topLeft, topRight, bottomLeft, bottomRight, none, reserved]
}

private boolean[] initializeFormationFlags() {
    return new boolean[4]; // [startLine, startSquare, dropLine, dropSquare]
}

private void handlePositionRequests(boolean[] positionFlags) {
    if (requesting_positions) {
        if (formation_line) {
            positionFlags[0] = random_bool_generator.nextBoolean(); // middle
            AJPFLogger.info(logname, "Random ag1 position(middle): " + positionFlags[0]);
            if (allpositions) {
                positionFlags[1] = random_bool_generator.nextBoolean(); // left
                AJPFLogger.info(logname, "Random ag1 position(left): " + positionFlags[1]);
                positionFlags[2] = random_bool_generator.nextBoolean(); // right
                AJPFLogger.info(logname, "Random ag1 position(right): " + positionFlags[2]);
            }
        }
        if (formation_square) {
            positionFlags[3] = random_bool_generator.nextBoolean(); // topLeft
            if (allpositions) {
                positionFlags[4] = random_bool_generator.nextBoolean(); // topRight
                positionFlags[5] = random_bool_generator.nextBoolean(); // bottomLeft
                positionFlags[6] = random_bool_generator.nextBoolean(); // bottomRight
            }
        }
    }
}

private void handleFormationRequests(boolean[] formationFlags) {
    if (requesting_formation) {
        if (formation_line) {
            formationFlags[0] = random_bool_generator.nextBoolean(); // startLine
            AJPFLogger.info(logname, "Random ag1 assume_formation(line): " + formationFlags[0]);
        }
        if (formation_square) {
            formationFlags[1] = random_bool_generator.nextBoolean(); // startSquare
        }
    }
}

private void addAg1Messages(Set<Message> messages, boolean[] positionFlags, boolean[] formationFlags) {
    Literal[] positionLiterals = {middle_pos, left_pos, right_pos, topleft_pos, topright_pos, bottomleft_pos, bottomright_pos, none_pos};
    Literal[] formationLiterals = {assuming_formation_line, assuming_formation_square, drop_line, drop_square};

    for (int i = 0; i < positionFlags.length - 1; i++) { // Exclude reserved
        if (positionFlags[i]) {
            messages.add(new Message(1, "aglead", "ag1", positionLiterals[i]));
        }
    }

    for (int i = 0; i < formationFlags.length; i++) {
        if (formationFlags[i]) {
            messages.add(new Message(i < 2 ? EASSAgent.PERFORM : 2, "aglead", "ag1", formationLiterals[i]));
        }
    }
}

private void addAgLeadMessages(Set<Message> messages, boolean[] maintainFlags, boolean[] brokenFlags, boolean[] sendPosFlags) {
    Literal[] maintainLiterals = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};
    Literal[] brokenLiterals = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};
    Literal[] sendPosLiterals = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};

    for (int i = 0; i < 4; i++) {
        if (maintainFlags[i]) {
            messages.add(new Message(1, "ag" + (i + 1), "aglead", maintainLiterals[i]));
        }
        if (brokenFlags[i]) {
            messages.add(new Message(1, "ag" + (i + 1), "aglead", brokenLiterals[i]));
        }
        if (sendPosFlags[i]) {
            messages.add(new Message(2, "ag" + (i + 1), "aglead", sendPosLiterals[i]));
        }
    }
}