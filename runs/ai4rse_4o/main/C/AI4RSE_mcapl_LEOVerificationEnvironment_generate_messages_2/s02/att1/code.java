public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();

    if (agName.equals("ag1") && change_message_ag1) {
        handleAg1Messages(messages);
        change_message_ag1 = false;
    }

    if (agName.equals("aglead") && change_message_aglead) {
        handleAgLeadMessages(messages);
        change_message_aglead = false;
    }

    return messages;
}

private void handleAg1Messages(Set<Message> messages) {
    boolean sendStartLine = false, sendStartSquare = false, dropline = false, dropsquare = false;
    boolean[] positions = new boolean[9]; // [middle, left, right, topleft, topright, bottomleft, bottomright, none]

    if (testing_movement) {
        if (requesting_positions) {
            handleAg1PositionRequests(positions);
        }
        if (requesting_formation) {
            sendStartLine = handleFormationRequest(formation_line, "line");
            sendStartSquare = handleFormationRequest(formation_square, "square");
        }
    }

    if (changing_formations) {
        dropline = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 drop_formation(line): " + dropline);
        dropsquare = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 drop_formation(square): " + dropsquare);
    }

    addMessagesForAg1(messages, sendStartLine, sendStartSquare, dropline, dropsquare, positions);
}

private void handleAg1PositionRequests(boolean[] positions) {
    if (formation_line) {
        positions[0] = random_bool_generator.nextBoolean(); // middle
        AJPFLogger.info(logname, "Random ag1 position(middle): " + positions[0]);
        if (allpositions) {
            positions[1] = random_bool_generator.nextBoolean(); // left
            AJPFLogger.info(logname, "Random ag1 position(left): " + positions[1]);
            positions[2] = random_bool_generator.nextBoolean(); // right
            AJPFLogger.info(logname, "Random ag1 position(right): " + positions[2]);
        }
    }
    if (formation_square) {
        positions[3] = random_bool_generator.nextBoolean(); // topleft
        if (allpositions) {
            positions[4] = random_bool_generator.nextBoolean(); // topright
            positions[5] = random_bool_generator.nextBoolean(); // bottomleft
            positions[6] = random_bool_generator.nextBoolean(); // bottomright
        }
    }
}

private boolean handleFormationRequest(boolean formation, String formationType) {
    if (formation) {
        boolean result = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 assume_formation(" + formationType + "): " + result);
        return result;
    }
    return false;
}

private void addMessagesForAg1(Set<Message> messages, boolean sendStartLine, boolean sendStartSquare, boolean dropline, boolean dropsquare, boolean[] positions) {
    if (sendStartLine) messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    if (sendStartSquare) messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
    if (positions[0]) messages.add(new Message(1, "aglead", "ag1", middle_pos));
    if (positions[1]) messages.add(new Message(1, "aglead", "ag1", left_pos));
    if (positions[2]) messages.add(new Message(1, "aglead", "ag1", right_pos));
    if (positions[3]) messages.add(new Message(1, "aglead", "ag1", topleft_pos));
    if (positions[4]) messages.add(new Message(1, "aglead", "ag1", topright_pos));
    if (positions[5]) messages.add(new Message(1, "aglead", "ag1", bottomleft_pos));
    if (positions[6]) messages.add(new Message(1, "aglead", "ag1", bottomright_pos));
    if (positions[7]) messages.add(new Message(1, "aglead", "ag1", none_pos));
    if (dropline) messages.add(new Message(2, "aglead", "ag1", drop_line));
    if (dropsquare) messages.add(new Message(2, "aglead", "ag1", drop_square));
}

private void handleAgLeadMessages(Set<Message> messages) {
    boolean[] maintain = new boolean[4]; // [ag1, ag2, ag3, ag4]
    boolean[] broken = new boolean[4];  // [ag1, ag2, ag3, ag4]
    boolean[] sendPos = new boolean[4]; // [ag1, ag2, ag3, ag4]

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

    addMessagesForAgLead(messages, maintain, broken, sendPos);
}

private void addMessagesForAgLead(Set<Message> messages, boolean[] maintain, boolean[] broken, boolean[] sendPos) {
    Literal[] maintainLiterals = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};
    Literal[] brokenLiterals = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};
    Literal[] sendPosLiterals = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};

    for (int i = 0; i < 4; i++) {
        if (maintain[i]) messages.add(new Message(1, "ag" + (i + 1), "aglead", maintainLiterals[i]));
        if (broken[i]) messages.add(new Message(1, "ag" + (i + 1), "aglead", brokenLiterals[i]));
        if (sendPos[i]) messages.add(new Message(2, "ag" + (i + 1), "aglead", sendPosLiterals[i]));
    }
}