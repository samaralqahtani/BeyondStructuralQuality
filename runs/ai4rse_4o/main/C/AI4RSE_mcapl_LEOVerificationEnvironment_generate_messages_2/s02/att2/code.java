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
    boolean[] formationFlags = handleFormationFlags();
    boolean[] positionFlags = handlePositionFlags();
    boolean[] dropFlags = handleDropFlags();

    addFormationMessages(messages, formationFlags);
    addPositionMessages(messages, positionFlags);
    addDropMessages(messages, dropFlags);
}

private boolean[] handleFormationFlags() {
    boolean sendStartLine = false, sendStartSquare = false;

    if (testing_movement && requesting_formation) {
        sendStartLine = handleRandomFlag(formation_line, "assume_formation(line)");
        sendStartSquare = handleRandomFlag(formation_square, "assume_formation(square)");
    }

    return new boolean[]{sendStartLine, sendStartSquare};
}

private boolean[] handlePositionFlags() {
    boolean[] positions = new boolean[7]; // [middle, left, right, topleft, topright, bottomleft, bottomright]

    if (testing_movement && requesting_positions) {
        if (formation_line) {
            positions[0] = handleRandomFlag(true, "position(middle)");
            if (allpositions) {
                positions[1] = handleRandomFlag(true, "position(left)");
                positions[2] = handleRandomFlag(true, "position(right)");
            }
        }
        if (formation_square) {
            positions[3] = handleRandomFlag(true, "position(topleft)");
            if (allpositions) {
                positions[4] = handleRandomFlag(true, "position(topright)");
                positions[5] = handleRandomFlag(true, "position(bottomleft)");
                positions[6] = handleRandomFlag(true, "position(bottomright)");
            }
        }
    }

    return positions;
}

private boolean[] handleDropFlags() {
    boolean dropline = false, dropsquare = false;

    if (changing_formations) {
        dropline = handleRandomFlag(true, "drop_formation(line)");
        dropsquare = handleRandomFlag(true, "drop_formation(square)");
    }

    return new boolean[]{dropline, dropsquare};
}

private void addFormationMessages(Set<Message> messages, boolean[] formationFlags) {
    if (formationFlags[0]) messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    if (formationFlags[1]) messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
}

private void addPositionMessages(Set<Message> messages, boolean[] positionFlags) {
    Literal[] positionLiterals = {middle_pos, left_pos, right_pos, topleft_pos, topright_pos, bottomleft_pos, bottomright_pos};

    for (int i = 0; i < positionFlags.length; i++) {
        if (positionFlags[i]) {
            messages.add(new Message(1, "aglead", "ag1", positionLiterals[i]));
        }
    }
}

private void addDropMessages(Set<Message> messages, boolean[] dropFlags) {
    if (dropFlags[0]) messages.add(new Message(2, "aglead", "ag1", drop_line));
    if (dropFlags[1]) messages.add(new Message(2, "aglead", "ag1", drop_square));
}

private void processAgLeadMessages(Set<Message> messages) {
    boolean[] maintainFlags = handleMaintainFlags();
    boolean[] brokenFlags = handleBrokenFlags();
    boolean[] sendPosFlags = handleSendPosFlags();

    addMaintainMessages(messages, maintainFlags);
    addBrokenMessages(messages, brokenFlags);
    addSendPosMessages(messages, sendPosFlags);
}

private boolean[] handleMaintainFlags() {
    boolean[] maintain = new boolean[4];

    for (int i = 0; i < 4; i++) {
        maintain[i] = handleRandomFlag(true, "maintaining(ag" + (i + 1) + ")");
    }

    return maintain;
}

private boolean[] handleBrokenFlags() {
    boolean[] broken = new boolean[4];

    if (testing_thrusters) {
        broken[0] = handleRandomFlag(true, "broken(ag1)");
        if (all_can_break) {
            for (int i = 1; i < 4; i++) {
                broken[i] = handleRandomFlag(true, "broken(ag" + (i + 1) + ")");
            }
        }
    }

    return broken;
}

private boolean[] handleSendPosFlags() {
    boolean[] sendPos = new boolean[4];

    if (requesting_positions) {
        for (int i = 0; i < 4; i++) {
            sendPos[i] = handleRandomFlag(true, "send_position(ag" + (i + 1) + ")");
        }
    }

    return sendPos;
}

private void addMaintainMessages(Set<Message> messages, boolean[] maintainFlags) {
    Literal[] maintainLiterals = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};

    for (int i = 0; i < maintainFlags.length; i++) {
        if (maintainFlags[i]) {
            messages.add(new Message(1, "ag" + (i + 1), "aglead", maintainLiterals[i]));
        }
    }
}

private void addBrokenMessages(Set<Message> messages, boolean[] brokenFlags) {
    Literal[] brokenLiterals = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};

    for (int i = 0; i < brokenFlags.length; i++) {
        if (brokenFlags[i]) {
            messages.add(new Message(1, "ag" + (i + 1), "aglead", brokenLiterals[i]));
        }
    }
}

private void addSendPosMessages(Set<Message> messages, boolean[] sendPosFlags) {
    Literal[] sendPosLiterals = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};

    for (int i = 0; i < sendPosFlags.length; i++) {
        if (sendPosFlags[i]) {
            messages.add(new Message(2, "ag" + (i + 1), "aglead", sendPosLiterals[i]));
        }
    }
}

private boolean handleRandomFlag(boolean condition, String logMessage) {
    if (condition) {
        boolean result = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random " + logMessage + ": " + result);
        return result;
    }
    return false;
}