public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();
    if ("ag1".equals(agName) && change_message_ag1) {
        generateAg1Messages(messages);
        change_message_ag1 = false;
    } else if ("aglead".equals(agName) && change_message_aglead) {
        generateAgLeadMessages(messages);
        change_message_aglead = false;
    }
    return messages;
}

private void generateAg1Messages(Set<Message> messages) {
    boolean send_start_line = false, send_start_square = false;
    boolean dropline = false, dropsquare = false;

    PositionFlags positionFlags = new PositionFlags();

    if (testing_movement) {
        if (requesting_positions) {
            handleAg1PositionRequests(positionFlags);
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

    addFormationMessages(messages, send_start_line, send_start_square);
    addPositionMessages(messages, positionFlags);
    addDropMessages(messages, dropline, dropsquare);
}

private void handleAg1PositionRequests(PositionFlags positionFlags) {
    if (formation_line) {
        positionFlags.send_middle = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 position(middle): " + positionFlags.send_middle);
        if (allpositions) {
            positionFlags.send_left = random_bool_generator.nextBoolean();
            AJPFLogger.info(logname, "Random ag1 position(left): " + positionFlags.send_left);
            positionFlags.send_right = random_bool_generator.nextBoolean();
            AJPFLogger.info(logname, "Random ag1 position(right): " + positionFlags.send_right);
        }
    }
    if (formation_square) {
        positionFlags.send_topleft = random_bool_generator.nextBoolean();
        if (allpositions) {
            positionFlags.send_topright = random_bool_generator.nextBoolean();
            positionFlags.send_bottomleft = random_bool_generator.nextBoolean();
            positionFlags.send_bottomright = random_bool_generator.nextBoolean();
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

private void addFormationMessages(Set<Message> messages, boolean send_start_line, boolean send_start_square) {
    addMessages(messages, send_start_line, assuming_formation_line, "aglead", "ag1");
    addMessages(messages, send_start_square, assuming_formation_square, "aglead", "ag1");
}

private void addPositionMessages(Set<Message> messages, PositionFlags positionFlags) {
    addMessages(messages, positionFlags.send_middle, middle_pos, "aglead", "ag1");
    addMessages(messages, positionFlags.send_left, left_pos, "aglead", "ag1");
    addMessages(messages, positionFlags.send_right, right_pos, "aglead", "ag1");
    addMessages(messages, positionFlags.send_topleft, topleft_pos, "aglead", "ag1");
    addMessages(messages, positionFlags.send_topright, topright_pos, "aglead", "ag1");
    addMessages(messages, positionFlags.send_bottomleft, bottomleft_pos, "aglead", "ag1");
    addMessages(messages, positionFlags.send_bottomright, bottomright_pos, "aglead", "ag1");
}

private void addDropMessages(Set<Message> messages, boolean dropline, boolean dropsquare) {
    addMessages(messages, dropline, drop_line, "aglead", "ag1");
    addMessages(messages, dropsquare, drop_square, "aglead", "ag1");
}

private void generateAgLeadMessages(Set<Message> messages) {
    MaintenanceFlags maintenanceFlags = new MaintenanceFlags();
    maintenanceFlags.ag1maintain = random_bool_generator.nextBoolean();
    maintenanceFlags.ag2maintain = random_bool_generator.nextBoolean();
    maintenanceFlags.ag3maintain = random_bool_generator.nextBoolean();
    maintenanceFlags.ag4maintain = random_bool_generator.nextBoolean();

    logMaintenanceFlags(maintenanceFlags);

    ThrusterFlags thrusterFlags = new ThrusterFlags();
    if (testing_thrusters) {
        thrusterFlags.ag1broken = random_bool_generator.nextBoolean();
        if (all_can_break) {
            thrusterFlags.ag2broken = random_bool_generator.nextBoolean();
            thrusterFlags.ag3broken = random_bool_generator.nextBoolean();
            thrusterFlags.ag4broken = random_bool_generator.nextBoolean();
        }
    }

    PositionRequestFlags positionRequestFlags = new PositionRequestFlags();
    if (requesting_positions) {
        handlePositionRequests(positionRequestFlags);
    }

    addMaintenanceMessages(messages, maintenanceFlags);
    addThrusterMessages(messages, thrusterFlags);
    addPositionRequestMessages(messages, positionRequestFlags);
}

private void logMaintenanceFlags(MaintenanceFlags maintenanceFlags) {
    AJPFLogger.info(logname, "Random aglead maintaining(ag1): " + maintenanceFlags.ag1maintain);
    AJPFLogger.info(logname, "Random aglead maintaining(ag2): " + maintenanceFlags.ag2maintain);
    AJPFLogger.info(logname, "Random aglead maintaining(ag3): " + maintenanceFlags.ag3maintain);
    AJPFLogger.info(logname, "Random aglead maintaining(ag4): " + maintenanceFlags.ag4maintain);
}

private void handlePositionRequests(PositionRequestFlags positionRequestFlags) {
    positionRequestFlags.ag1_sendpos = random_bool_generator.nextBoolean();
    AJPFLogger.info(logname, "Random ag1 send_position(ag1): " + positionRequestFlags.ag1_sendpos);
    positionRequestFlags.ag2_sendpos = random_bool_generator.nextBoolean();
    AJPFLogger.info(logname, "Random ag1 send_position(ag2): " + positionRequestFlags.ag2_sendpos);
    positionRequestFlags.ag3_sendpos = random_bool_generator.nextBoolean();
    AJPFLogger.info(logname, "Random ag1 send_position(ag3): " + positionRequestFlags.ag3_sendpos);
    positionRequestFlags.ag4_sendpos = random_bool_generator.nextBoolean();
    AJPFLogger.info(logname, "Random ag1 send_position(ag4): " + positionRequestFlags.ag4_sendpos);
}

private void addMaintenanceMessages(Set<Message> messages, MaintenanceFlags maintenanceFlags) {
    addMessages(messages, maintenanceFlags.ag1maintain, ag1_maintaining, "ag1", "aglead");
    addMessages(messages, maintenanceFlags.ag2maintain, ag2_maintaining, "ag2", "aglead");
    addMessages(messages, maintenanceFlags.ag3maintain, ag3_maintaining, "ag3", "aglead");
    addMessages(messages, maintenanceFlags.ag4maintain, ag4_maintaining, "ag4", "aglead");
}

private void addThrusterMessages(Set<Message> messages, ThrusterFlags thrusterFlags) {
    addMessages(messages, thrusterFlags.ag1broken, ag1_ab_broken, "ag1", "aglead");
    addMessages(messages, thrusterFlags.ag2broken, ag2_ab_broken, "ag2", "aglead");
    addMessages(messages, thrusterFlags.ag3broken, ag3_ab_broken, "ag3", "aglead");
    addMessages(messages, thrusterFlags.ag4broken, ag4_ab_broken, "ag4", "aglead");
}

private void addPositionRequestMessages(Set<Message> messages, PositionRequestFlags positionRequestFlags) {
    addMessages(messages, positionRequestFlags.ag1_sendpos, send_pos_ag1, "ag1", "aglead");
    addMessages(messages, positionRequestFlags.ag2_sendpos, send_pos_ag2, "ag2", "aglead");
    addMessages(messages, positionRequestFlags.ag3_sendpos, send_pos_ag3, "ag3", "aglead");
    addMessages(messages, positionRequestFlags.ag4_sendpos, send_pos_ag4, "ag4", "aglead");
}

private void addMessages(Set<Message> messages, boolean condition, Literal content, String sender, String receiver) {
    if (condition) {
        messages.add(new Message(1, sender, receiver, content));
    }
}

private static class PositionFlags {
    boolean send_middle, send_left, send_right;
    boolean send_topleft, send_topright, send_bottomleft, send_bottomright;
}

private static class MaintenanceFlags {
    boolean ag1maintain, ag2maintain, ag3maintain, ag4maintain;
}

private static class ThrusterFlags {
    boolean ag1broken, ag2broken, ag3broken, ag4broken;
}

private static class PositionRequestFlags {
    boolean ag1_sendpos, ag2_sendpos, ag3_sendpos, ag4_sendpos;
}