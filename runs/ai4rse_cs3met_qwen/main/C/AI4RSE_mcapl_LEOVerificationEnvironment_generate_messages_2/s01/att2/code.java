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
    
    try {
        Ag1MessageState state = new Ag1MessageState();
        
        if (testing_movement) {
            processMovementTesting(state);
        }
        
        if (changing_formations) {
            processFormationChanges(state);
        }
        
        addAg1MessagesFromState(messages, state);
    } finally {
        change_message_ag1 = false;
    }
}

private static class Ag1MessageState {
    boolean sendStartLine = false;
    boolean sendStartSquare = false;
    boolean sendMiddle = false;
    boolean sendLeft = false;
    boolean sendRight = false;
    boolean sendTopleft = false;
    boolean sendTopright = false;
    boolean sendBottomleft = false;
    boolean sendBottomright = false;
    boolean dropline = false;
    boolean dropsquare = false;
}

private void processMovementTesting(Ag1MessageState state) {
    if (requesting_positions) {
        processPositionRequests(state);
    }
    if (requesting_formation) {
        processFormationRequests(state);
    }
}

private void processPositionRequests(Ag1MessageState state) {
    if (formation_line) {
        state.sendMiddle = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random ag1 position(middle): " + state.sendMiddle);
        if (allpositions) {
            state.sendLeft = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                           "Random ag1 position(left): " + state.sendLeft);
            state.sendRight = random_bool_generator.nextBoolean();                            
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                           "Random ag1 position(right): " + state.sendRight);
        }
    }
    if (formation_square) {
        state.sendTopleft = random_bool_generator.nextBoolean();
        if (allpositions) {
            state.sendTopright = random_bool_generator.nextBoolean();
            state.sendBottomleft = random_bool_generator.nextBoolean();    
            state.sendBottomright = random_bool_generator.nextBoolean();                            
        }
    }
}

private void processFormationRequests(Ag1MessageState state) {
    if (formation_line) {
        state.sendStartLine = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random ag1 assume_formation(line): " + state.sendStartLine);
    }
    if (formation_square) {
        state.sendStartSquare = random_bool_generator.nextBoolean();
    }
}

private void processFormationChanges(Ag1MessageState state) {
    state.dropline = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                   "Random ag1 drop_formation(line): " + state.dropline);
    state.dropsquare = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                   "Random ag1 drop_formation(square): " + state.dropsquare);
}

private void addAg1MessagesFromState(TreeSet<Message> messages, Ag1MessageState state) {
    if (state.sendStartLine) {
        messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    }
    if (state.sendStartSquare) {
        messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
    }
    if (state.sendMiddle) {
        messages.add(new Message(1, "aglead", "ag1", middle_pos));
    }
    if (state.sendLeft) {
        messages.add(new Message(1, "aglead", "ag1", left_pos));
    }
    if (state.sendRight) {
        messages.add(new Message(1, "aglead", "ag1", right_pos));
    }
    if (state.sendTopleft) {
        messages.add(new Message(1, "aglead", "ag1", topleft_pos));
    }
    if (state.sendTopright) {
        messages.add(new Message(1, "aglead", "ag1", topright_pos));
    }
    if (state.sendBottomleft) {
        messages.add(new Message(1, "aglead", "ag1", bottomleft_pos));
    }
    if (state.sendBottomright) {
        messages.add(new Message(1, "aglead", "ag1", bottomright_pos));
    }
    if (state.dropline) {
        messages.add(new Message(2, "aglead", "ag1", drop_line));
    }
    if (state.dropsquare) {
        messages.add(new Message(2, "aglead", "ag1", drop_square));
    }
}

private void handleAgLeadMessages(TreeSet<Message> messages) {
    if (!change_message_aglead) {
        return;
    }
    
    try {
        AgLeadMessageState state = new AgLeadMessageState();
        
        generateMaintenanceFlags(state);
        if (testing_thrusters) {
            generateBrokenFlags(state);
        }
        if (requesting_positions) {
            generateSendPositionFlags(state);
        }
        
        addAgLeadMessagesFromState(messages, state);
    } finally {
        change_message_aglead = false;
    }
}

private static class AgLeadMessageState {
    final boolean[] maintains = new boolean[4];
    final boolean[] brokens = new boolean[4];
    final boolean[] sendPositions = new boolean[4];
}

private void generateMaintenanceFlags(AgLeadMessageState state) {
    for (int i = 0; i < 4; i++) {
        state.maintains[i] = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random aglead maintaining(ag" + (i+1) + "): " + state.maintains[i]);
    }
}

private void generateBrokenFlags(AgLeadMessageState state) {
    state.brokens[0] = random_bool_generator.nextBoolean();
    if (all_can_break) {
        for (int i = 1; i < 4; i++) {
            state.brokens[i] = random_bool_generator.nextBoolean();
        }
    }
}

private void generateSendPositionFlags(AgLeadMessageState state) {
    for (int i = 0; i < 4; i++) {
        state.sendPositions[i] = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random ag1 send_position(ag" + (i+1) + "): " + state.sendPositions[i]);
    }
}

private void addAgLeadMessagesFromState(TreeSet<Message> messages, AgLeadMessageState state) {
    Literal[] maintainingLiterals = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};
    Literal[] brokenLiterals = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};
    Literal[] sendPosLiterals = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};
    String[] agentNames = {"ag1", "ag2", "ag3", "ag4"};
    
    for (int i = 0; i < 4; i++) {
        if (state.maintains[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", maintainingLiterals[i]));
        }
        
        if (state.brokens[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", brokenLiterals[i]));
        }
        
        if (state.sendPositions[i]) {
            messages.add(new Message(2, agentNames[i], "aglead", sendPosLiterals[i]));
        }
    }
}