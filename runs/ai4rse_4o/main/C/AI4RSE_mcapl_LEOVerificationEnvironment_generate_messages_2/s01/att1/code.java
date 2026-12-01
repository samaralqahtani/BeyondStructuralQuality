public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();
    if ("ag1".equals(agName)) {
        if (change_message_ag1) {
            generateAg1Messages(messages);
            change_message_ag1 = false;
        }
    } else if ("aglead".equals(agName)) {
        if (change_message_aglead) {
            generateAgLeadMessages(messages);
            change_message_aglead = false;
        }
    }
    return messages;
}

private void generateAg1Messages(Set<Message> messages) {
    boolean send_start_line = false, send_start_square = false;
    boolean send_middle = false, send_left = false, send_right = false;
    boolean send_topleft = false, send_topright = false, send_bottomleft = false, send_bottomright = false;
    boolean dropline = false, dropsquare = false;

    if (testing_movement) {
        if (requesting_positions) {
            handleAg1PositionRequests();
        }
        if (requesting_formation) {
            send_start_line = handleFormationRequest(formation_line, "line");
            send_start_square = handleFormationRequest(formation_square, "square");
        }
    }

    if (changing_formations) {
        dropline = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 drop_formation(line): " + dropline);
        dropsquare = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 drop_formation(square): " + dropsquare);
    }

    addMessages(messages, send_start_line, assuming_formation_line, "aglead", "ag1");
    addMessages(messages, send_start_square, assuming_formation_square, "aglead", "ag1");
    addPositionMessages(messages, send_middle, middle_pos);
    addPositionMessages(messages, send_left, left_pos);
    addPositionMessages(messages, send_right, right_pos);
    addPositionMessages(messages, send_topleft, topleft_pos);
    addPositionMessages(messages, send_topright, topright_pos);
    addPositionMessages(messages, send_bottomleft, bottomleft_pos);
    addPositionMessages(messages, send_bottomright, bottomright_pos);
    addMessages(messages, dropline, drop_line, "aglead", "ag1");
    addMessages(messages, dropsquare, drop_square, "aglead", "ag1");
}

private void handleAg1PositionRequests() {
    if (formation_line) {
        send_middle = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 position(middle): " + send_middle);
        if (allpositions) {
            send_left = random_bool_generator.nextBoolean();
            AJPFLogger.info(logname, "Random ag1 position(left): " + send_left);
            send_right = random_bool_generator.nextBoolean();
            AJPFLogger.info(logname, "Random ag1 position(right): " + send_right);
        }
    }
    if (formation_square) {
        send_topleft = random_bool_generator.nextBoolean();
        if (allpositions) {
            send_topright = random_bool_generator.nextBoolean();
            send_bottomleft = random_bool_generator.nextBoolean();
            send_bottomright = random_bool_generator.nextBoolean();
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

private void generateAgLeadMessages(Set<Message> messages) {
    boolean ag1maintain = random_bool_generator.nextBoolean();
    boolean ag2maintain = random_bool_generator.nextBoolean();
    boolean ag3maintain = random_bool_generator.nextBoolean();
    boolean ag4maintain = random_bool_generator.nextBoolean();

    AJPFLogger.info(logname, "Random aglead maintaining(ag1): " + ag1maintain);
    AJPFLogger.info(logname, "Random aglead maintaining(ag2): " + ag2maintain);
    AJPFLogger.info(logname, "Random aglead maintaining(ag3): " + ag3maintain);
    AJPFLogger.info(logname, "Random aglead maintaining(ag4): " + ag4maintain);

    boolean ag1broken = false, ag2broken = false, ag3broken = false, ag4broken = false;
    if (testing_thrusters) {
        ag1broken = random_bool_generator.nextBoolean();
        if (all_can_break) {
            ag2broken = random_bool_generator.nextBoolean();
            ag3broken = random_bool_generator.nextBoolean();
            ag4broken = random_bool_generator.nextBoolean();
        }
    }

    boolean ag1_sendpos = handleSendPositionRequest("ag1");
    boolean ag2_sendpos = handleSendPositionRequest("ag2");
    boolean ag3_sendpos = handleSendPositionRequest("ag3");
    boolean ag4_sendpos = handleSendPositionRequest("ag4");

    addMessages(messages, ag1maintain, ag1_maintaining, "ag1", "aglead");
    addMessages(messages, ag2maintain, ag2_maintaining, "ag2", "aglead");
    addMessages(messages, ag3maintain, ag3_maintaining, "ag3", "aglead");
    addMessages(messages, ag4maintain, ag4_maintaining, "ag4", "aglead");

    addMessages(messages, ag1broken, ag1_ab_broken, "ag1", "aglead");
    addMessages(messages, ag2broken, ag2_ab_broken, "ag2", "aglead");
    addMessages(messages, ag3broken, ag3_ab_broken, "ag3", "aglead");
    addMessages(messages, ag4broken, ag4_ab_broken, "ag4", "aglead");

    addMessages(messages, ag1_sendpos, send_pos_ag1, "ag1", "aglead");
    addMessages(messages, ag2_sendpos, send_pos_ag2, "ag2", "aglead");
    addMessages(messages, ag3_sendpos, send_pos_ag3, "ag3", "aglead");
    addMessages(messages, ag4_sendpos, send_pos_ag4, "ag4", "aglead");
}

private boolean handleSendPositionRequest(String agent) {
    boolean result = random_bool_generator.nextBoolean();
    AJPFLogger.info(logname, "Random " + agent + " send_position(" + agent + "): " + result);
    return result;
}

private void addMessages(Set<Message> messages, boolean condition, Literal content, String sender, String receiver) {
    if (condition) {
        messages.add(new Message(1, sender, receiver, content));
    }
}

private void addPositionMessages(Set<Message> messages, boolean condition, Literal position) {
    addMessages(messages, condition, position, "aglead", "ag1");
}