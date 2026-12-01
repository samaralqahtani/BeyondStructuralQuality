public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<Message>();
    
    if (agName.equals("ag1")) {
        messages.addAll(generateAg1Messages());
    } else if (agName.equals("aglead")) {
        messages.addAll(generateAgLeadMessages());
    }
    
    return messages;
}

private Set<Message> generateAg1Messages() {
    TreeSet<Message> messages = new TreeSet<Message>();
    
    if (!change_message_ag1) {
        return messages;
    }
    
    Ag1MessageData data = new Ag1MessageData();
    
    if (testing_movement) {
        populateMovementData(data);
    }
    
    if (changing_formations) {
        populateFormationChangeData(data);
    }
    
    addAg1MessagesFromData(messages, data);
    change_message_ag1 = false;
    
    return messages;
}

private void populateMovementData(Ag1MessageData data) {
    if (requesting_positions) {
        populatePositionRequests(data);
    }
    if (requesting_formation) {
        populateFormationRequests(data);
    }
}

private void populatePositionRequests(Ag1MessageData data) {
    if (formation_line) {
        data.send_middle = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 position(middle): " + data.send_middle);
        if (allpositions) {
            data.send_left = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                "Random ag1 position(left): " + data.send_left);
            data.send_right = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                "Random ag1 position(right): " + data.send_right);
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

private void populateFormationRequests(Ag1MessageData data) {
    if (formation_line) {
        data.send_start_line = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 assume_formation(line): " + data.send_start_line);
    }
    if (formation_square) {
        data.send_start_square = random_bool_generator.nextBoolean();
    }
}

private void populateFormationChangeData(Ag1MessageData data) {
    data.dropline = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 drop_formation(line): " + data.dropline);
    data.dropsquare = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 drop_formation(square): " + data.dropsquare);
}

private void addAg1MessagesFromData(TreeSet<Message> messages, Ag1MessageData data) {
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

private Set<Message> generateAgLeadMessages() {
    TreeSet<Message> messages = new TreeSet<Message>();
    
    if (!change_message_aglead) {
        return messages;
    }
    
    AgLeadMessageData data = generateAgLeadMessageData();
    addAgLeadMessagesFromData(messages, data);
    change_message_aglead = false;
    
    return messages;
}

private AgLeadMessageData generateAgLeadMessageData() {
    AgLeadMessageData data = new AgLeadMessageData();
    
    data.ag1maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random aglead maintaining(ag1): " + data.ag1maintain);
    data.ag2maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random aglead maintaining(ag2): " + data.ag2maintain);
    data.ag3maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random aglead maintaining(ag3): " + data.ag3maintain);
    data.ag4maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random aglead maintaining(ag4): " + data.ag4maintain);
        
    if (testing_thrusters) {
        data.ag1broken = random_bool_generator.nextBoolean();
        if (all_can_break) {
            data.ag2broken = random_bool_generator.nextBoolean();
            data.ag3broken = random_bool_generator.nextBoolean();
            data.ag4broken = random_bool_generator.nextBoolean();
        }
    }
    
    if (requesting_positions) {
        data.ag1_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 send_position(ag1): " + data.ag1_sendpos);
        data.ag2_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 send_position(ag2): " + data.ag2_sendpos);
        data.ag3_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 send_position(ag3): " + data.ag3_sendpos);
        data.ag4_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 send_position(ag4): " + data.ag4_sendpos);
    }
    
    return data;
}

private void addAgLeadMessagesFromData(TreeSet<Message> messages, AgLeadMessageData data) {
    if (data.ag1maintain) {
        messages.add(new Message(1, "ag1", "aglead", ag1_maintaining));
    }
    if (data.ag2maintain) {
        messages.add(new Message(1, "ag2", "aglead", ag2_maintaining));
    }
    if (data.ag3maintain) {
        messages.add(new Message(1, "ag3", "aglead", ag3_maintaining));
    }
    if (data.ag4maintain) {
        messages.add(new Message(1, "ag4", "aglead", ag4_maintaining));
    }
    if (data.ag1broken) {
        messages.add(new Message(1, "ag1", "aglead", ag1_ab_broken));
    }
    if (data.ag2broken) {
        messages.add(new Message(1, "ag2", "aglead", ag2_ab_broken));
    }
    if (data.ag3broken) {
        messages.add(new Message(1, "ag3", "aglead", ag3_ab_broken));
    }
    if (data.ag4broken) {
        messages.add(new Message(1, "ag4", "aglead", ag4_ab_broken));
    }
    if (data.ag1_sendpos) {
        messages.add(new Message(2, "ag1", "aglead", send_pos_ag1));
    }
    if (data.ag2_sendpos) {
        messages.add(new Message(2, "ag2", "aglead", send_pos_ag2));
    }
    if (data.ag3_sendpos) {
        messages.add(new Message(2, "ag3", "aglead", send_pos_ag3));
    }
    if (data.ag4_sendpos) {
        messages.add(new Message(2, "ag4", "aglead", send_pos_ag4));
    }
}

// Helper classes to encapsulate message data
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
    boolean ag1maintain = false;
    boolean ag2maintain = false;
    boolean ag3maintain = false;
    boolean ag4maintain = false;
    boolean ag1broken = false;
    boolean ag2broken = false;
    boolean ag3broken = false;
    boolean ag4broken = false;
    boolean ag1_sendpos = false;
    boolean ag2_sendpos = false;
    boolean ag3_sendpos = false;
    boolean ag4_sendpos = false;
}