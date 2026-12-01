public Set<Message> generate_messages(String AgName, Action act) {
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
    
    Ag1MessageData data = new Ag1MessageData();
    
    if (testing_movement) {
        populatePositionData(data);
        populateFormationData(data);
    }
    
    if (changing_formations) {
        data.dropline = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(line): " + data.dropline);
        data.dropsquare = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(square): " + data.dropsquare);
    }
    
    addAg1MessagesToList(messages, data);
    change_message_ag1 = false;
}

private void populatePositionData(Ag1MessageData data) {
    if (!requesting_positions) {
        return;
    }
    
    if (formation_line) {
        data.send_middle = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(middle): " + data.send_middle);
        if (allpositions) {
            data.send_left = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(left): " + data.send_left);
            data.send_right = random_bool_generator.nextBoolean();                            
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(right): " + data.send_right);
        }
    }
    
    if (formation_square) {
        data.send_topleft = random_bool_generator.nextBoolean();
        if (allpositions) {
            data.send_topright = random_bool_generator.nextBoolean();
            data.send_bottomleft = random_bool_generator.nextBoolean();    
            data.send_bottomright = random_bool_generator.nextBoolean();                            
        }
    }
}

private void populateFormationData(Ag1MessageData data) {
    if (!requesting_formation) {
        return;
    }
    
    if (formation_line) {
        data.send_start_line = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 assume_formation(line): " + data.send_start_line);
    }
    
    if (formation_square) {
        data.send_start_square = random_bool_generator.nextBoolean();
    }
}

private void addAg1MessagesToList(TreeSet<Message> messages, Ag1MessageData data) {
    if (data.send_start_line) {
        messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    }
    if (data.send_start_square) {
        messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
    }
    if (data.send_middle) {
        messages.add(new Message(1, "aglead", "ag1", middle_pos));
    }
    if (data.send_left) {
        messages.add(new Message(1, "aglead", "ag1", left_pos));
    }
    if (data.send_right) {
        messages.add(new Message(1, "aglead", "ag1", right_pos));
    }
    if (data.send_topleft) {
        messages.add(new Message(1, "aglead", "ag1", topleft_pos));
    }
    if (data.send_topright) {
        messages.add(new Message(1, "aglead", "ag1", topright_pos));
    }
    if (data.send_bottomleft) {
        messages.add(new Message(1, "aglead", "ag1", bottomleft_pos));
    }
    if (data.send_bottomright) {
        messages.add(new Message(1, "aglead", "ag1", bottomright_pos));
    }
    if (data.send_none) {
        messages.add(new Message(1, "aglead", "ag1", none_pos));
    }
    if (data.dropline) {
        messages.add(new Message(2, "aglead", "ag1", drop_line));
    }
    if (data.dropsquare) {
        messages.add(new Message(2, "aglead", "ag1", drop_square));
    }
}

private void generateAgLeadMessages(TreeSet<Message> messages) {
    if (!change_message_aglead) {
        return;
    }
    
    AgLeadMessageData data = new AgLeadMessageData();
    
    populateMaintainingStatus(data);
    populateBrokenThrusters(data);
    populateSendPositions(data);
    
    addAgLeadMessagesToList(messages, data);
    change_message_aglead = false;
}

private void populateMaintainingStatus(AgLeadMessageData data) {
    for (int i = 0; i < 4; i++) {
        data.maintains[i] = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random aglead maintaining(ag" + (i+1) + "): " + data.maintains[i]);
    }
}

private void populateBrokenThrusters(AgLeadMessageData data) {
    if (testing_thrusters) {
        data.brokens[0] = random_bool_generator.nextBoolean();
        if (all_can_break) {
            for (int i = 1; i < 4; i++) {
                data.brokens[i] = random_bool_generator.nextBoolean();
            }
        }
    }
}

private void populateSendPositions(AgLeadMessageData data) {
    if (requesting_positions) {
        for (int i = 0; i < 4; i++) {
            data.sendPositions[i] = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                           "Random ag1 send_position(ag" + (i+1) + "): " + data.sendPositions[i]);
        }
    }
}

private void addAgLeadMessagesToList(TreeSet<Message> messages, AgLeadMessageData data) {
    Literal[] maintainingLiterals = {ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining};
    Literal[] brokenLiterals = {ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken};
    Literal[] sendPosLiterals = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};
    String[] agentNames = {"ag1", "ag2", "ag3", "ag4"};
    
    for (int i = 0; i < 4; i++) {
        if (data.maintains[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", maintainingLiterals[i]));
        }
        
        if (data.brokens[i]) {
            messages.add(new Message(1, agentNames[i], "aglead", brokenLiterals[i]));
        }
        
        if (data.sendPositions[i]) {
            messages.add(new Message(2, agentNames[i], "aglead", sendPosLiterals[i]));
        }
    }
}

// Data holder classes to reduce parameter passing
private static class Ag1MessageData {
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

private static class AgLeadMessageData {
    boolean[] maintains = new boolean[4];
    boolean[] brokens = new boolean[4];
    boolean[] sendPositions = new boolean[4];
}