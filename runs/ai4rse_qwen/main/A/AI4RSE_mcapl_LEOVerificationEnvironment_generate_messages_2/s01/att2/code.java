public Set<Message> generate_messages(String agName, Action act) {
    TreeSet<Message> messages = new TreeSet<Message>();
    
    if (agName.equals("ag1") && change_message_ag1) {
        generateAg1Messages(messages);
        change_message_ag1 = false;
    } else if (agName.equals("aglead") && change_message_aglead) {
        generateAgLeadMessages(messages);
        change_message_aglead = false;
    }
    
    return messages;
}

private void generateAg1Messages(TreeSet<Message> messages) {
    Ag1MessageFlags flags = new Ag1MessageFlags();
    
    if (testing_movement) {
        processMovementTesting(flags);
    }
    
    if (changing_formations) {
        processFormationChanges(flags);
    }
    
    addAg1MessagesBasedOnFlags(messages, flags);
}

private void processMovementTesting(Ag1MessageFlags flags) {
    if (requesting_positions) {
        processPositionRequests(flags);
    }
    
    if (requesting_formation) {
        processFormationRequests(flags);
    }
}

private void processPositionRequests(Ag1MessageFlags flags) {
    if (formation_line) {
        flags.send_middle = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random ag1 position(middle): " + flags.send_middle);
        if (allpositions) {
            flags.send_left = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                           "Random ag1 position(left): " + flags.send_left);
            flags.send_right = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                           "Random ag1 position(right): " + flags.send_right);
        }
    }
    
    if (formation_square) {
        flags.send_topleft = random_bool_generator.nextBoolean();
        if (allpositions) {
            flags.send_topright = random_bool_generator.nextBoolean();
            flags.send_bottomleft = random_bool_generator.nextBoolean();
            flags.send_bottomright = random_bool_generator.nextBoolean();
        }
    }
}

private void processFormationRequests(Ag1MessageFlags flags) {
    if (formation_line) {
        flags.send_start_line = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random ag1 assume_formation(line): " + flags.send_start_line);
    }
    
    if (formation_square) {
        flags.send_start_square = random_bool_generator.nextBoolean();
    }
}

private void processFormationChanges(Ag1MessageFlags flags) {
    flags.dropline = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                   "Random ag1 drop_formation(line): " + flags.dropline);
    flags.dropsquare = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                   "Random ag1 drop_formation(square): " + flags.dropsquare);
}

private void addAg1MessagesBasedOnFlags(TreeSet<Message> messages, Ag1MessageFlags flags) {
    if (flags.send_start_line) {
        messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    }
    if (flags.send_start_square) {
        messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
    }
    if (flags.send_middle) {
        messages.add(new Message(1, "aglead", "ag1", middle_pos));
    }
    if (flags.send_left) {
        messages.add(new Message(1, "aglead", "ag1", left_pos));
    }
    if (flags.send_right) {
        messages.add(new Message(1, "aglead", "ag1", right_pos));
    }
    if (flags.send_topleft) {
        messages.add(new Message(1, "aglead", "ag1", topleft_pos));
    }
    if (flags.send_topright) {
        messages.add(new Message(1, "aglead", "ag1", topright_pos));
    }
    if (flags.send_bottomleft) {
        messages.add(new Message(1, "aglead", "ag1", bottomleft_pos));
    }
    if (flags.send_bottomright) {
        messages.add(new Message(1, "aglead", "ag1", bottomright_pos));
    }
    if (flags.send_none) {
        messages.add(new Message(1, "aglead", "ag1", none_pos));
    }
    if (flags.dropline) {
        messages.add(new Message(2, "aglead", "ag1", drop_line));
    }
    if (flags.dropsquare) {
        messages.add(new Message(2, "aglead", "ag1", drop_square));
    }
}

private void generateAgLeadMessages(TreeSet<Message> messages) {
    AgentStatus[] agentStatuses = initializeAgentStatuses();
    
    if (testing_thrusters) {
        updateBrokenThrusters(agentStatuses);
    }
    
    if (requesting_positions) {
        updateSendPositions(agentStatuses);
    }
    
    addAgLeadMessagesBasedOnStatus(messages, agentStatuses);
}

private AgentStatus[] initializeAgentStatuses() {
    String[] agentNames = {"ag1", "ag2", "ag3", "ag4"};
    AgentStatus[] statuses = new AgentStatus[4];
    
    for (int i = 0; i < 4; i++) {
        boolean isMaintaining = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random aglead maintaining(" + agentNames[i] + "): " + isMaintaining);
        statuses[i] = new AgentStatus(agentNames[i], isMaintaining);
    }
    
    return statuses;
}

private void updateBrokenThrusters(AgentStatus[] agentStatuses) {
    agentStatuses[0].isBroken = random_bool_generator.nextBoolean();
    if (all_can_break) {
        for (int i = 1; i < 4; i++) {
            agentStatuses[i].isBroken = random_bool_generator.nextBoolean();
        }
    }
}

private void updateSendPositions(AgentStatus[] agentStatuses) {
    String[] agentNames = {"ag1", "ag2", "ag3", "ag4"};
    for (int i = 0; i < 4; i++) {
        agentStatuses[i].shouldSendPosition = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random ag1 send_position(" + agentNames[i] + "): " + agentStatuses[i].shouldSendPosition);
    }
}

private void addAgLeadMessagesBasedOnStatus(TreeSet<Message> messages, AgentStatus[] agentStatuses) {
    String[] maintainingMessages = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};
    String[] brokenMessages = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};
    String[] positionMessages = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};
    
    for (int i = 0; i < agentStatuses.length; i++) {
        if (agentStatuses[i].isMaintaining) {
            messages.add(new Message(1, agentStatuses[i].agentName, "aglead", maintainingMessages[i]));
        }
        
        if (agentStatuses[i].isBroken) {
            messages.add(new Message(1, agentStatuses[i].agentName, "aglead", brokenMessages[i]));
        }
        
        if (agentStatuses[i].shouldSendPosition) {
            messages.add(new Message(2, agentStatuses[i].agentName, "aglead", positionMessages[i]));
        }
    }
}

// Helper classes to encapsulate state
private static class Ag1MessageFlags {
    boolean send_start_line = false;
    boolean send_start_square = false;
    boolean send_middle = false;
    boolean send_left = false;
    boolean send_right = false;
    boolean send_topleft = false;
    boolean send_topright = false;
    boolean send_bottomleft = false;
    boolean send_bottomright = false;
    boolean send_none = false;
    boolean dropline = false;
    boolean dropsquare = false;
}

private static class AgentStatus {
    final String agentName;
    boolean isMaintaining;
    boolean isBroken = false;
    boolean shouldSendPosition = false;
    
    AgentStatus(String agentName, boolean isMaintaining) {
        this.agentName = agentName;
        this.isMaintaining = isMaintaining;
    }
}