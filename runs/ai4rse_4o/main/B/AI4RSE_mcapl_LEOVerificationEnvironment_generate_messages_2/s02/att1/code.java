public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();
    if (agName.equals("ag1") && change_message_ag1) {
        generateAg1Messages(messages);
        change_message_ag1 = false;
    } else if (agName.equals("aglead") && change_message_aglead) {
        generateAgLeadMessages(messages);
        change_message_aglead = false;
    }
    return messages;
}

private void generateAg1Messages(Set<Message> messages) {
    boolean sendStartLine = false, sendStartSquare = false;
    boolean sendMiddle = false, sendLeft = false, sendRight = false;
    boolean sendTopLeft = false, sendTopRight = false, sendBottomLeft = false, sendBottomRight = false;
    boolean dropLine = false, dropSquare = false;

    if (testing_movement) {
        sendStartLine = handleFormationRequests(sendStartLine, sendStartSquare);
        sendMiddle = handlePositionRequests(sendMiddle, sendLeft, sendRight, sendTopLeft, sendTopRight, sendBottomLeft, sendBottomRight);
    }

    if (changing_formations) {
        dropLine = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 drop_formation(line): " + dropLine);
        dropSquare = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 drop_formation(square): " + dropSquare);
    }

    addMessages(messages, sendStartLine, sendStartSquare, sendMiddle, sendLeft, sendRight, sendTopLeft, sendTopRight, sendBottomLeft, sendBottomRight, dropLine, dropSquare);
}

private boolean handleFormationRequests(boolean sendStartLine, boolean sendStartSquare) {
    if (requesting_formation) {
        if (formation_line) {
            sendStartLine = random_bool_generator.nextBoolean();
            AJPFLogger.info(logname, "Random ag1 assume_formation(line): " + sendStartLine);
        }
        if (formation_square) {
            sendStartSquare = random_bool_generator.nextBoolean();
        }
    }
    return sendStartLine;
}

private boolean handlePositionRequests(boolean sendMiddle, boolean sendLeft, boolean sendRight, boolean sendTopLeft, boolean sendTopRight, boolean sendBottomLeft, boolean sendBottomRight) {
    if (requesting_positions) {
        if (formation_line) {
            sendMiddle = random_bool_generator.nextBoolean();
            AJPFLogger.info(logname, "Random ag1 position(middle): " + sendMiddle);
            if (allpositions) {
                sendLeft = random_bool_generator.nextBoolean();
                AJPFLogger.info(logname, "Random ag1 position(left): " + sendLeft);
                sendRight = random_bool_generator.nextBoolean();
                AJPFLogger.info(logname, "Random ag1 position(right): " + sendRight);
            }
        }
        if (formation_square) {
            sendTopLeft = random_bool_generator.nextBoolean();
            if (allpositions) {
                sendTopRight = random_bool_generator.nextBoolean();
                sendBottomLeft = random_bool_generator.nextBoolean();
                sendBottomRight = random_bool_generator.nextBoolean();
            }
        }
    }
    return sendMiddle;
}

private void addMessages(Set<Message> messages, boolean sendStartLine, boolean sendStartSquare, boolean sendMiddle, boolean sendLeft, boolean sendRight, boolean sendTopLeft, boolean sendTopRight, boolean sendBottomLeft, boolean sendBottomRight, boolean dropLine, boolean dropSquare) {
    if (sendStartLine) messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    if (sendStartSquare) messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
    if (sendMiddle) messages.add(new Message(1, "aglead", "ag1", middle_pos));
    if (sendLeft) messages.add(new Message(1, "aglead", "ag1", left_pos));
    if (sendRight) messages.add(new Message(1, "aglead", "ag1", right_pos));
    if (sendTopLeft) messages.add(new Message(1, "aglead", "ag1", topleft_pos));
    if (sendTopRight) messages.add(new Message(1, "aglead", "ag1", topright_pos));
    if (sendBottomLeft) messages.add(new Message(1, "aglead", "ag1", bottomleft_pos));
    if (sendBottomRight) messages.add(new Message(1, "aglead", "ag1", bottomright_pos));
    if (dropLine) messages.add(new Message(2, "aglead", "ag1", drop_line));
    if (dropSquare) messages.add(new Message(2, "aglead", "ag1", drop_square));
}

private void generateAgLeadMessages(Set<Message> messages) {
    boolean[] maintain = new boolean[4];
    boolean[] broken = new boolean[4];
    boolean[] sendPos = new boolean[4];

    for (int i = 0; i < 4; i++) {
        maintain[i] = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random aglead maintaining(ag" + (i + 1) + "): " + maintain[i]);
    }

    if (testing_thrusters) {
        broken[0] = random_bool_generator.nextBoolean();
        if (all_can_break) {
            for (int i = 1; i < 4; i++) {
                broken[i] = random_bool_generator.nextBoolean();
            }
        }
    }

    if (requesting_positions) {
        for (int i = 0; i < 4; i++) {
            sendPos[i] = random_bool_generator.nextBoolean();
            AJPFLogger.info(logname, "Random aglead send_position(ag" + (i + 1) + "): " + sendPos[i]);
        }
    }

    addAgLeadMessages(messages, maintain, broken, sendPos);
}

private void addAgLeadMessages(Set<Message> messages, boolean[] maintain, boolean[] broken, boolean[] sendPos) {
    Literal[] maintainLiterals = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};
    Literal[] brokenLiterals = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};
    Literal[] sendPosLiterals = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};

    for (int i = 0; i < 4; i++) {
        if (maintain[i]) messages.add(new Message(1, "ag" + (i + 1), "aglead", maintainLiterals[i]));
        if (broken[i]) messages.add(new Message(1, "ag" + (i + 1), "aglead", brokenLiterals[i]));
        if (sendPos[i]) messages.add(new Message(2, "ag" + (i + 1), "aglead", sendPosLiterals[i]));
    }
}