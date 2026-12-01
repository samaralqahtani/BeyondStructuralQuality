public Set<Message> generate_messages(String agName, Action act) {
    TreeSet<Message> messages = new TreeSet<Message>();
    
    if (agName.equals("ag1")) {
        handleAg1Messages(messages);
    } else if (agName.equals("aglead")) {
        handleAgLeadMessages(messages);
    }
    
    return messages;
}

private void handleAg1Messages(TreeSet<Message> messages) {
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
        handleMovementTesting(messages, send_start_line, send_start_square, 
                              send_middle, send_left, send_right, send_topleft,
                              send_topright, send_bottomleft, send_bottomright);
    }

    if (changing_formations) {
        dropline = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random ag1 drop_formation(line): " + dropline);
        dropsquare = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random ag1 drop_formation(square): " + dropsquare);
    }

    addAg1Messages(messages, send_start_line, send_start_square, send_middle,
                   send_left, send_right, send_topleft, send_topright,
                   send_bottomleft, send_bottomright, send_none, dropline, dropsquare);
    
    change_message_ag1 = false;
}

private void handleMovementTesting(TreeSet<Message> messages, 
                                  boolean send_start_line, boolean send_start_square,
                                  boolean send_middle, boolean send_left, boolean send_right,
                                  boolean send_topleft, boolean send_topright,
                                  boolean send_bottomleft, boolean send_bottomright) {
    if (requesting_positions) {
        if (formation_line) {
            send_middle = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                           "Random ag1 position(middle): " + send_middle);
            if (allpositions) {
                send_left = random_bool_generator.nextBoolean();
                AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                               "Random ag1 position(left): " + send_left);
                send_right = random_bool_generator.nextBoolean();                            
                AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                               "Random ag1 position(right): " + send_right);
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
    if (requesting_formation) {
        if (formation_line) {
            send_start_line = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                           "Random ag1 assume_formation(line): " + send_start_line);
        }
        if (formation_square) {
            send_start_square = random_bool_generator.nextBoolean();
        }
    }
}

private void addAg1Messages(TreeSet<Message> messages,
                           boolean send_start_line, boolean send_start_square,
                           boolean send_middle, boolean send_left, boolean send_right,
                           boolean send_topleft, boolean send_topright,
                           boolean send_bottomleft, boolean send_bottomright,
                           boolean send_none, boolean dropline, boolean dropsquare) {
    if (send_start_line) {
        Message msg = new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line);
        messages.add(msg);
    }
    if (send_start_square) {
        Message msg = new Message(2, "aglead", "ag1", assuming_formation_square);
        messages.add(msg);
    }
    if (send_middle) {
        Message msg = new Message(1, "aglead", "ag1", middle_pos);
        messages.add(msg);
    }
    if (send_left) {
        Message msg = new Message(1, "aglead", "ag1", left_pos);
        messages.add(msg);
    }
    if (send_right) {
        Message msg = new Message(1, "aglead", "ag1", right_pos);
        messages.add(msg);
    }
    if (send_topleft) {
        Message msg = new Message(1, "aglead", "ag1", topleft_pos);
        messages.add(msg);
    }
    if (send_topright) {
        Message msg = new Message(1, "aglead", "ag1", topright_pos);
        messages.add(msg);
    }
    if (send_bottomleft) {
        Message msg = new Message(1, "aglead", "ag1", bottomleft_pos);
        messages.add(msg);
    }
    if (send_bottomright) {
        Message msg = new Message(1, "aglead", "ag1", bottomright_pos);
        messages.add(msg);
    }
    if (send_none) {
        Message msg = new Message(1, "aglead", "ag1", none_pos);
        messages.add(msg);
    }
    if (dropline) {
        Message msg = new Message(2, "aglead", "ag1", drop_line);
        messages.add(msg);
    }
    if (dropsquare) {
        Message msg = new Message(2, "aglead", "ag1", drop_square);
        messages.add(msg);
    }
}

private void handleAgLeadMessages(TreeSet<Message> messages) {
    if (!change_message_aglead) {
        return;
    }
    
    boolean[] maintains = new boolean[4];
    boolean[] brokens = new boolean[4];
    boolean[] sendPositions = new boolean[4];
    String[] agentNames = {"ag1", "ag2", "ag3", "ag4"};
    
    // Initialize maintaining statuses
    for (int i = 0; i < 4; i++) {
        maintains[i] = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random aglead maintaining(" + agentNames[i] + "): " + maintains[i]);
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
    
    // Handle requesting positions
    if (requesting_positions) {
        for (int i = 0; i < 4; i++) {
            sendPositions[i] = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                           "Random ag1 send_position(" + agentNames[i] + "): " + sendPositions[i]);
        }
    }
    
    // Add messages
    addAgLeadMessages(messages, agentNames, maintains, brokens, sendPositions);
    
    change_message_aglead = false;
}

private void addAgLeadMessages(TreeSet<Message> messages, String[] agentNames,
                              boolean[] maintains, boolean[] brokens, boolean[] sendPositions) {
    String[] maintainingMessages = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};
    String[] brokenMessages = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};
    String[] positionMessages = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};
    
    for (int i = 0; i < 4; i++) {
        if (maintains[i]) {
            Message msg = new Message(1, agentNames[i], "aglead", maintainingMessages[i]);
            messages.add(msg);
        }
        
        if (brokens[i]) {
            Message msg = new Message(1, agentNames[i], "aglead", brokenMessages[i]);
            messages.add(msg);
        }
        
        if (sendPositions[i]) {
            Message msg = new Message(2, agentNames[i], "aglead", positionMessages[i]);
            messages.add(msg);
        }
    }
}