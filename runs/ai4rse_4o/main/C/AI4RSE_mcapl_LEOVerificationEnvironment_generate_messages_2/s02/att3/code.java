public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();

    if (agName.equals("ag1") && change_message_ag1) {
        processAgentMessages(messages, "ag1");
        change_message_ag1 = false;
    }

    if (agName.equals("aglead") && change_message_aglead) {
        processAgentMessages(messages, "aglead");
        change_message_aglead = false;
    }

    return messages;
}

private void processAgentMessages(Set<Message> messages, String agent) {
    if (agent.equals("ag1")) {
        processAg1Messages(messages);
    } else if (agent.equals("aglead")) {
        processAgLeadMessages(messages);
    }
}

private void processAg1Messages(Set<Message> messages) {
    boolean[] formationFlags = generateFormationFlags();
    boolean[] positionFlags = generatePositionFlags();
    boolean[] dropFlags = generateDropFlags();

    addMessages(messages, formationFlags, new Literal[]{assuming_formation_line, assuming_formation_square}, "aglead", "ag1", EASSAgent.PERFORM);
    addMessages(messages, positionFlags, new Literal[]{middle_pos, left_pos, right_pos, topleft_pos, topright_pos, bottomleft_pos, bottomright_pos}, "aglead", "ag1", 1);
    addMessages(messages, dropFlags, new Literal[]{drop_line, drop_square}, "aglead", "ag1", 2);
}

private void processAgLeadMessages(Set<Message> messages) {
    boolean[] maintainFlags = generateMaintainFlags();
    boolean[] brokenFlags = generateBrokenFlags();
    boolean[] sendPosFlags = generateSendPosFlags();

    addMessages(messages, maintainFlags, new Literal[]{ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining}, "ag1", "aglead", 1);
    addMessages(messages, brokenFlags, new Literal[]{ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken}, "ag1", "aglead", 1);
    addMessages(messages, sendPosFlags, new Literal[]{send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4}, "ag1", "aglead", 2);
}

private boolean[] generateFormationFlags() {
    boolean sendStartLine = false, sendStartSquare = false;

    if (testing_movement && requesting_formation) {
        sendStartLine = generateRandomFlag(formation_line, "assume_formation(line)");
        sendStartSquare = generateRandomFlag(formation_square, "assume_formation(square)");
    }

    return new boolean[]{sendStartLine, sendStartSquare};
}

private boolean[] generatePositionFlags() {
    boolean[] positions = new boolean[7]; // [middle, left, right, topleft, topright, bottomleft, bottomright]

    if (testing_movement && requesting_positions) {
        if (formation_line) {
            positions[0] = generateRandomFlag(true, "position(middle)");
            if (allpositions) {
                positions[1] = generateRandomFlag(true, "position(left)");
                positions[2] = generateRandomFlag(true, "position(right)");
            }
        }
        if (formation_square) {
            positions[3] = generateRandomFlag(true, "position(topleft)");
            if (allpositions) {
                positions[4] = generateRandomFlag(true, "position(topright)");
                positions[5] = generateRandomFlag(true, "position(bottomleft)");
                positions[6] = generateRandomFlag(true, "position(bottomright)");
            }
        }
    }

    return positions;
}

private boolean[] generateDropFlags() {
    boolean dropline = false, dropsquare = false;

    if (changing_formations) {
        dropline = generateRandomFlag(true, "drop_formation(line)");
        dropsquare = generateRandomFlag(true, "drop_formation(square)");
    }

    return new boolean[]{dropline, dropsquare};
}

private boolean[] generateMaintainFlags() {
    boolean[] maintain = new boolean[4];

    for (int i = 0; i < 4; i++) {
        maintain[i] = generateRandomFlag(true, "maintaining(ag" + (i + 1) + ")");
    }

    return maintain;
}

private boolean[] generateBrokenFlags() {
    boolean[] broken = new boolean[4];

    if (testing_thrusters) {
        broken[0] = generateRandomFlag(true, "broken(ag1)");
        if (all_can_break) {
            for (int i = 1; i < 4; i++) {
                broken[i] = generateRandomFlag(true, "broken(ag" + (i + 1) + ")");
            }
        }
    }

    return broken;
}

private boolean[] generateSendPosFlags() {
    boolean[] sendPos = new boolean[4];

    if (requesting_positions) {
        for (int i = 0; i < 4; i++) {
            sendPos[i] = generateRandomFlag(true, "send_position(ag" + (i + 1) + ")");
        }
    }

    return sendPos;
}

private void addMessages(Set<Message> messages, boolean[] flags, Literal[] literals, String receiver, String sender, int performative) {
    for (int i = 0; i < flags.length; i++) {
        if (flags[i]) {
            messages.add(new Message(performative, receiver, sender, literals[i]));
        }
    }
}

private boolean generateRandomFlag(boolean condition, String logMessage) {
    if (condition) {
        boolean result = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random " + logMessage + ": " + result);
        return result;
    }
    return false;
}