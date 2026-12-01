public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();
    if ("ag1".equals(agName)) {
        if (change_message_ag1) {
            processAg1Messages(messages);
            change_message_ag1 = false;
        }
    } else if ("aglead".equals(agName)) {
        if (change_message_aglead) {
            processAgLeadMessages(messages);
            change_message_aglead = false;
        }
    }
    return messages;
}

private void processAg1Messages(Set<Message> messages) {
    boolean send_start_line = false, send_start_square = false;
    boolean dropline = false, dropsquare = false;

    PositionFlags positionFlags = new PositionFlags();

    if (testing_movement) {
        if (requesting_positions) {
            handlePositionRequests(positionFlags);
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
    addDropFormationMessages(messages, dropline, dropsquare);
}

private void handlePositionRequests(PositionFlags positionFlags) {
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
    if (send_start_line) {
        messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    }
    if (send_start_square) {
        messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_square));
    }
}

private void addPositionMessages(Set<Message> messages, PositionFlags positionFlags) {
    addMessageIfTrue(messages, positionFlags.send_middle, middle_pos);
    addMessageIfTrue(messages, positionFlags.send_left, left_pos);
    addMessageIfTrue(messages, positionFlags.send_right, right_pos);
    addMessageIfTrue(messages, positionFlags.send_topleft, topleft_pos);
    addMessageIfTrue(messages, positionFlags.send_topright, topright_pos);
    addMessageIfTrue(messages, positionFlags.send_bottomleft, bottomleft_pos);
    addMessageIfTrue(messages, positionFlags.send_bottomright, bottomright_pos);
}

private void addDropFormationMessages(Set<Message> messages, boolean dropline, boolean dropsquare) {
    if (dropline) {
        messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", drop_line));
    }
    if (dropsquare) {
        messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", drop_square));
    }
}

private void processAgLeadMessages(Set<Message> messages) {
    AgentFlags agentFlags = new AgentFlags();

    agentFlags.ag1maintain = random_bool_generator.nextBoolean();
    agentFlags.ag2maintain = random_bool_generator.nextBoolean();
    agentFlags.ag3maintain = random_bool_generator.nextBoolean();
    agentFlags.ag4maintain = random_bool_generator.nextBoolean();

    logAgentMaintenance(agentFlags);

    if (testing_thrusters) {
        agentFlags.ag1broken = random_bool_generator.nextBoolean();
        if (all_can_break) {
            agentFlags.ag2broken = random_bool_generator.nextBoolean();
            agentFlags.ag3broken = random_bool_generator.nextBoolean();
            agentFlags.ag4broken = random_bool_generator.nextBoolean();
        }
    }

    handleSendPositionRequests(agentFlags);

    addAgentMaintenanceMessages(messages, agentFlags);
    addAgentBrokenMessages(messages, agentFlags);
    addSendPositionMessages(messages, agentFlags);
}

private void logAgentMaintenance(AgentFlags agentFlags) {
    AJPFLogger.info(logname, "Random aglead maintaining(ag1): " + agentFlags.ag1maintain);
    AJPFLogger.info(logname, "Random aglead maintaining(ag2): " + agentFlags.ag2maintain);
    AJPFLogger.info(logname, "Random aglead maintaining(ag3): " + agentFlags.ag3maintain);
    AJPFLogger.info(logname, "Random aglead maintaining(ag4): " + agentFlags.ag4maintain);
}

private void handleSendPositionRequests(AgentFlags agentFlags) {
    if (requesting_positions) {
        agentFlags.ag1_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 send_position(ag1): " + agentFlags.ag1_sendpos);
        agentFlags.ag2_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 send_position(ag2): " + agentFlags.ag2_sendpos);
        agentFlags.ag3_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 send_position(ag3): " + agentFlags.ag3_sendpos);
        agentFlags.ag4_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, "Random ag1 send_position(ag4): " + agentFlags.ag4_sendpos);
    }
}

private void addAgentMaintenanceMessages(Set<Message> messages, AgentFlags agentFlags) {
    addMessageIfTrue(messages, agentFlags.ag1maintain, ag1_maintaining, "ag1");
    addMessageIfTrue(messages, agentFlags.ag2maintain, ag2_maintaining, "ag2");
    addMessageIfTrue(messages, agentFlags.ag3maintain, ag3_maintaining, "ag3");
    addMessageIfTrue(messages, agentFlags.ag4maintain, ag4_maintaining, "ag4");
}

private void addAgentBrokenMessages(Set<Message> messages, AgentFlags agentFlags) {
    addMessageIfTrue(messages, agentFlags.ag1broken, ag1_ab_broken, "ag1");
    addMessageIfTrue(messages, agentFlags.ag2broken, ag2_ab_broken, "ag2");
    addMessageIfTrue(messages, agentFlags.ag3broken, ag3_ab_broken, "ag3");
    addMessageIfTrue(messages, agentFlags.ag4broken, ag4_ab_broken, "ag4");
}

private void addSendPositionMessages(Set<Message> messages, AgentFlags agentFlags) {
    addMessageIfTrue(messages, agentFlags.ag1_sendpos, send_pos_ag1, "ag1");
    addMessageIfTrue(messages, agentFlags.ag2_sendpos, send_pos_ag2, "ag2");
    addMessageIfTrue(messages, agentFlags.ag3_sendpos, send_pos_ag3, "ag3");
    addMessageIfTrue(messages, agentFlags.ag4_sendpos, send_pos_ag4, "ag4");
}

private void addMessageIfTrue(Set<Message> messages, boolean condition, Literal content, String sender) {
    if (condition) {
        messages.add(new Message(EASSAgent.PERFORM, sender, "aglead", content));
    }
}

private void addMessageIfTrue(Set<Message> messages, boolean condition, Literal content) {
    if (condition) {
        messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", content));
    }
}

private static class PositionFlags {
    boolean send_middle, send_left, send_right;
    boolean send_topleft, send_topright, send_bottomleft, send_bottomright;
}

private static class AgentFlags {
    boolean ag1maintain, ag2maintain, ag3maintain, ag4maintain;
    boolean ag1broken, ag2broken, ag3broken, ag4broken;
    boolean ag1_sendpos, ag2_sendpos, ag3_sendpos, ag4_sendpos;
}