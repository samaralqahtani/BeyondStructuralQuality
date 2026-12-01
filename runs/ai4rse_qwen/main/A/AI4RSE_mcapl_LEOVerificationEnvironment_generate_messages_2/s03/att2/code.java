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
        handleMovementTesting(flags);
    }
    
    if (changing_formations) {
        handleFormationChanges(flags);
    }
    
    addAg1Messages(messages, flags);
}

private void handleMovementTesting(Ag1MessageFlags flags) {
    if (requesting_positions) {
        handlePositionRequests(flags);
    }
    
    if (requesting_formation) {
        handleFormationRequests(flags);
    }
}

private void handlePositionRequests(Ag1MessageFlags flags) {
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

private void handleFormationRequests(Ag1MessageFlags flags) {
    if (formation_line) {
        flags.send_start_line = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                      "Random ag1 assume_formation(line): " + flags.send_start_line);
    }
    if (formation_square) {
        flags.send_start_square = random_bool_generator.nextBoolean();
    }
}

private void handleFormationChanges(Ag1MessageFlags flags) {
    flags.dropline = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                  "Random ag1 drop_formation(line): " + flags.dropline);
    flags.dropsquare = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                  "Random ag1 drop_formation(square): " + flags.dropsquare);
}

private void addAg1Messages(TreeSet<Message> messages, Ag1MessageFlags flags) {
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
    AgLeadMessageFlags flags = new AgLeadMessageFlags();
    String[] agentNames = {"ag1", "ag2", "ag3", "ag4"};
    
    // Handle maintenance flags
    handleMaintenanceFlags(flags, agentNames);
    
    // Handle broken thrusters
    if (testing_thrusters) {
        handleBrokenThrusters(flags);
    }
    
    // Handle position requests
    if (requesting_positions) {
        handlePositionSending(flags, agentNames);
    }
    
    addAgLeadMessages(messages, flags, agentNames);
}

private void handleMaintenanceFlags(AgLeadMessageFlags flags, String[] agentNames) {
    for (int i = 0; i < 4; i++) {
        flags.maintains[i] = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                      "Random aglead maintaining(" + agentNames[i] + "): " + flags.maintains[i]);
    }
}

private void handleBrokenThrusters(AgLeadMessageFlags flags) {
    flags.brokens[0] = random_bool_generator.nextBoolean();
    if (all_can_break) {
        flags.brokens[1] = random_bool_generator.nextBoolean();
        flags.brokens[2] = random_bool_generator.nextBoolean();
        flags.brokens[3] = random_bool_generator.nextBoolean();
    }
}

private void handlePositionSending(AgLeadMessageFlags flags, String[] agentNames) {
    for (int i = 0; i < 4; i++) {
        flags.sendPositions[i] = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                      "Random ag1 send_position(" + agentNames[i] + "): " + flags.sendPositions[i]);
    }
}

private void addAgLeadMessages(TreeSet<Message> messages, AgLeadMessageFlags flags, String[] agentNames) {
    String[] maintainingMessages = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};
    String[] brokenMessages = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};
    String[] positionMessages = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};
    
    // Add maintaining messages
    for (int i = 0; i < 4; i++) {
        if (flags.maintains[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", maintainingMessages[i]));
        }
    }
    
    // Add broken messages
    for (int i = 0; i < 4; i++) {
        if (flags.brokens[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", brokenMessages[i]));
        }
    }
    
    // Add position messages
    for (int i = 0; i < 4; i++) {
        if (flags.sendPositions[i]) {
            messages.add(new Message(2, agentNames[i], "aglead", positionMessages[i]));
        }
    }
}

// Helper classes to encapsulate flags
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

private static class AgLeadMessageFlags {
    boolean[] maintains = new boolean[4];
    boolean[] brokens = new boolean[4];
    boolean[] sendPositions = new boolean[4];
}