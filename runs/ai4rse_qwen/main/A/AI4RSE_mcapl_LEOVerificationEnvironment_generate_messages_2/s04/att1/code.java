public Set<Message> generate_messages(String agName, Action act) {
    TreeSet<Message> messages = new TreeSet<Message>();
    
    if (agName.equals("ag1")) {
        generateAg1Messages(messages);
    } else if (agName.equals("aglead")) {
        generateAgLeadMessages(messages);
    }
    
    return messages;
}

private void generateAg1Messages(TreeSet<Message> messages) {
    if (!change_message_ag1) {
        return;
    }
    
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

    if (testing_movement) {
        handleMovementTesting(messages);
    }
    
    if (changing_formations) {
        dropline = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(line): " + dropline);
        dropsquare = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(square): " + dropsquare);
    }
    
    addAg1Messages(messages, send_start_line, send_start_square, send_middle, 
                   send_left, send_right, send_topleft, send_topright, 
                   send_bottomleft, send_bottomright, send_none, dropline, dropsquare);
    
    change_message_ag1 = false;
}

private void handleMovementTesting(TreeSet<Message> messages) {
    if (requesting_positions) {
        if (formation_line) {
            // Handle line formation positions
        }
        if (formation_square) {
            // Handle square formation positions
        }
    }
    if (requesting_formation) {
        // Handle formation requests
    }
}

private void addAg1Messages(TreeSet<Message> messages, 
                           boolean send_start_line, boolean send_start_square,
                           boolean send_middle, boolean send_left, boolean send_right,
                           boolean send_topleft, boolean send_topright,
                           boolean send_bottomleft, boolean send_bottomright,
                           boolean send_none, boolean dropline, boolean dropsquare) {
    
    if (send_start_line) {
        messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    }
    if (send_start_square) {
        messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
    }
    if (send_middle) {
        messages.add(new Message(1, "aglead", "ag1", middle_pos));
    }
    if (send_left) {
        messages.add(new Message(1, "aglead", "ag1", left_pos));
    }
    if (send_right) {
        messages.add(new Message(1, "aglead", "ag1", right_pos));
    }
    if (send_topleft) {
        messages.add(new Message(1, "aglead", "ag1", topleft_pos));
    }
    if (send_topright) {
        messages.add(new Message(1, "aglead", "ag1", topright_pos));
    }
    if (send_bottomleft) {
        messages.add(new Message(1, "aglead", "ag1", bottomleft_pos));
    }
    if (send_bottomright) {
        messages.add(new Message(1, "aglead", "ag1", bottomright_pos));
    }
    if (send_none) {
        messages.add(new Message(1, "aglead", "ag1", none_pos));
    }
    if (dropline) {
        messages.add(new Message(2, "aglead", "ag1", drop_line));
    }
    if (dropsquare) {
        messages.add(new Message(2, "aglead", "ag1", drop_square));
    }
}

private void generateAgLeadMessages(TreeSet<Message> messages) {
    if (!change_message_aglead) {
        return;
    }
    
    boolean[] maintains = new boolean[4];
    boolean[] brokens = new boolean[4];
    boolean[] sendPositions = new boolean[4];
    
    // Generate random values for maintenance
    for (int i = 0; i < 4; i++) {
        maintains[i] = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random aglead maintaining(ag" + (i+1) + "): " + maintains[i]);
    }
    
    // Handle broken thrusters
    if (testing_thrusters) {
        brokens[0] = random_bool_generator.nextBoolean();
        if (all_can_break) {
            for (int i = 1; i < 4; i++) {
                brokens[i] = random_bool_generator.nextBoolean();
            }
        }
    }
    
    // Handle position requests
    if (requesting_positions) {
        for (int i = 0; i < 4; i++) {
            sendPositions[i] = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                           "Random ag1 send_position(ag" + (i+1) + "): " + sendPositions[i]);
        }
    }
    
    addAgLeadMessages(messages, maintains, brokens, sendPositions);
    change_message_aglead = false;
}

private void addAgLeadMessages(TreeSet<Message> messages, 
                              boolean[] maintains, boolean[] brokens, boolean[] sendPositions) {
    String[] agentNames = {"ag1", "ag2", "ag3", "ag4"};
    
    // Add maintenance messages
    for (int i = 0; i < 4; i++) {
        if (maintains[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", getMaintainingConstant(i)));
        }
    }
    
    // Add broken messages
    for (int i = 0; i < 4; i++) {
        if (brokens[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", getBrokenConstant(i)));
        }
    }
    
    // Add position messages
    for (int i = 0; i < 4; i++) {
        if (sendPositions[i]) {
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