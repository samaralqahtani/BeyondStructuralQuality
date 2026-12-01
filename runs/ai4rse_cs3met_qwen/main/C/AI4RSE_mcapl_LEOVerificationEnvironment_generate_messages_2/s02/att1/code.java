public Set<Message> generate_messages(String AgName, Action act) {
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
    boolean dropline = false;
    boolean dropsquare = false;

    if (testing_movement) {
        handlePositionRequests(messages);
        handleFormationRequests();
    }
    
    if (changing_formations) {
        dropline = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(line): " + dropline);
        dropsquare = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(square): " + dropsquare);
    }
    
    addAg1Messages(messages, send_start_line, send_start_square, send_middle, 
                   send_left, send_right, send_topleft, send_topright, 
                   send_bottomleft, send_bottomright, dropline, dropsquare);
                   
    change_message_ag1 = false;
}

private void handlePositionRequests(TreeSet<Message> messages) {
    if (requesting_positions) {
        if (formation_line) {
            send_middle = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(middle): " + send_middle);
            if (allpositions) {
                send_left = random_bool_generator.nextBoolean();
                AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(left): " + send_left);
                send_right = random_bool_generator.nextBoolean();                            
                AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(right): " + send_right);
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
}

private void handleFormationRequests() {
    if (requesting_formation) {
        if (formation_line) {
            send_start_line = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 assume_formation(line): " + send_start_line);
        }
        if (formation_square) {
            send_start_square = random_bool_generator.nextBoolean();
        }
    }
}

private void addAg1Messages(TreeSet<Message> messages, boolean send_start_line, 
                           boolean send_start_square, boolean send_middle,
                           boolean send_left, boolean send_right, boolean send_topleft,
                           boolean send_topright, boolean send_bottomleft, 
                           boolean send_bottomright, boolean dropline, boolean dropsquare) {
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

private void handleAgLeadMessages(TreeSet<Message> messages) {
    if (!change_message_aglead) {
        return;
    }
    
    boolean[] maintains = new boolean[4];
    boolean[] brokens = new boolean[4];
    boolean[] sendPositions = new boolean[4];
    
    // Generate random values for maintaining status
    for (int i = 0; i < 4; i++) {
        maintains[i] = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random aglead maintaining(ag" + (i+1) + "): " + maintains[i]);
    }
    
    // Generate random values for broken thrusters
    if (testing_thrusters) {
        brokens[0] = random_bool_generator.nextBoolean();
        if (all_can_break) {
            for (int i = 1; i < 4; i++) {
                brokens[i] = random_bool_generator.nextBoolean();
            }
        }
    }
    
    // Generate random values for sending positions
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

private void addAgLeadMessages(TreeSet<Message> messages, boolean[] maintains, 
                              boolean[] brokens, boolean[] sendPositions) {
    Literal[] maintainingLiterals = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};
    Literal[] brokenLiterals = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};
    Literal[] sendPosLiterals = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};
    String[] agentNames = {"ag1", "ag2", "ag3", "ag4"};
    
    for (int i = 0; i < 4; i++) {
        if (maintains[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", maintainingLiterals[i]));
        }
        
        if (brokens[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", brokenLiterals[i]));
        }
        
        if (sendPositions[i]) {
            messages.add(new Message(2, agentNames[i], "aglead", sendPosLiterals[i]));
        }
    }
}