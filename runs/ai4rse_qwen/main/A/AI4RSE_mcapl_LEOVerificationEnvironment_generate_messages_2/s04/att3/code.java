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
        handleAg1MovementTesting(flags);
    }
    
    if (changing_formations) {
        handleAg1FormationChanges(flags);
    }
    
    addAg1Messages(messages, flags);
}

private void handleAg1MovementTesting(Ag1MessageFlags flags) {
    if (requesting_positions) {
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
    
    if (requesting_formation) {
        if (formation_line) {
            flags.send_start_line = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                          "Random ag1 assume_formation(line): " + flags.send_start_line);
        }
        if (formation_square) {
            flags.send_start_square = random_bool_generator.nextBoolean();
        }
    }
}

private void handleAg1FormationChanges(Ag1MessageFlags flags) {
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
    
    // Generate random values for maintenance
    for (int i = 0; i < 4; i++) {
        flags.maintains[i] = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random aglead maintaining(ag" + (i+1) + "): " + flags.maintains[i]);
    }
    
    // Handle broken thrusters
    if (testing_thrusters) {
        flags.brokens[0] = random_bool_generator.nextBoolean();
        if (all_can_break) {
            for (int i = 1; i < 4; i++) {
                flags.brokens[i] = random_bool_generator.nextBoolean();
            }
        }
    }
    
    // Handle position requests
    if (requesting_positions) {
        for (int i = 0; i < 4; i++) {
            flags.sendPositions[i] = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                           "Random ag1 send_position(ag" + (i+1) + "): " + flags.sendPositions[i]);
        }
    }
    
    addAgLeadMessages(messages, flags);
}

private void addAgLeadMessages(TreeSet<Message> messages, AgLeadMessageFlags flags) {
    String[] agentNames = {"ag1", "ag2", "ag3", "ag4"};
    
    // Add maintenance messages
    for (int i = 0; i < 4; i++) {
        if (flags.maintains[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", getMaintainingConstant(i)));
        }
    }
    
    // Add broken messages
    for (int i = 0; i < 4; i++) {
        if (flags.brokens[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", getBrokenConstant(i)));
        }
    }
    
    // Add position messages
    for (int i = 0; i < 4; i++) {
        if (flags.sendPositions[i]) {
            messages.add(new Message(2, agentNames[i], "aglead", getPositionConstant(i)));
        }
    }
}

private Object getMaintainingConstant(int index) {
    switch (index) {
        case 0: return ag1_maintaining;
        case 1: return ag2_maintaining;
        case 2: return ag3_maintaining;
        case 3: return ag4_maintaining;
        default: return null;
    }
}

private Object getBrokenConstant(int index) {
    switch (index) {
        case 0: return ag1_ab_broken;
        case 1: return ag2_ab_broken;
        case 2: return ag3_ab_broken;
        case 3: return ag4_ab_broken;
        default: return null;
    }
}

private Object getPositionConstant(int index) {
    switch (index) {
        case 0: return send_pos_ag1;
        case 1: return send_pos_ag2;
        case 2: return send_pos_ag3;
        case 3: return send_pos_ag4;
        default: return null;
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