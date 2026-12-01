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
    
    MessageGeneratorConfig config = createAg1MessageConfig();
    addFormationMessages(messages, config);
    addPositionMessages(messages, config);
    addDropFormationMessages(messages, config);
    
    change_message_ag1 = false;
    return messages;
}

private MessageGeneratorConfig createAg1MessageConfig() {
    MessageGeneratorConfig config = new MessageGeneratorConfig();
    
    if (testing_movement) {
        if (requesting_positions) {
            handlePositionRequests(config);
        }
        if (requesting_formation) {
            handleFormationRequests(config);
        }
    }
    
    if (changing_formations) {
        config.dropline = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(line): " + config.dropline);
        config.dropsquare = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(square): " + config.dropsquare);
    }
    
    return config;
}

private void handlePositionRequests(MessageGeneratorConfig config) {
    if (formation_line) {
        config.send_middle = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(middle): " + config.send_middle);
        if (allpositions) {
            config.send_left = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(left): " + config.send_left);
            config.send_right = random_bool_generator.nextBoolean();                            
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(right): " + config.send_right);
        }
    }
    if (formation_square) {
        config.send_topleft = random_bool_generator.nextBoolean();
        if (allpositions) {
            config.send_topright = random_bool_generator.nextBoolean();
            config.send_bottomleft = random_bool_generator.nextBoolean();    
            config.send_bottomright = random_bool_generator.nextBoolean();                            
        }
    }
}

private void handleFormationRequests(MessageGeneratorConfig config) {
    if (formation_line) {
        config.send_start_line = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 assume_formation(line): " + config.send_start_line);
    }
    if (formation_square) {
        config.send_start_square = random_bool_generator.nextBoolean();
    }
}

private void addFormationMessages(TreeSet<Message> messages, MessageGeneratorConfig config) {
    if (config.send_start_line) {
        messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    }
    if (config.send_start_square) {
        messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
    }
}

private void addPositionMessages(TreeSet<Message> messages, MessageGeneratorConfig config) {
    if (config.send_middle) {
        messages.add(new Message(1, "aglead", "ag1", middle_pos));
    }
    if (config.send_left) {
        messages.add(new Message(1, "aglead", "ag1", left_pos));
    }
    if (config.send_right) {
        messages.add(new Message(1, "aglead", "ag1", right_pos));
    }
    if (config.send_topleft) {
        messages.add(new Message(1, "aglead", "ag1", topleft_pos));
    }
    if (config.send_topright) {
        messages.add(new Message(1, "aglead", "ag1", topright_pos));
    }
    if (config.send_bottomleft) {
        messages.add(new Message(1, "aglead", "ag1", bottomleft_pos));
    }
    if (config.send_bottomright) {
        messages.add(new Message(1, "aglead", "ag1", bottomright_pos));
    }
    if (config.send_none) {
        messages.add(new Message(1, "aglead", "ag1", none_pos));
    }
}

private void addDropFormationMessages(TreeSet<Message> messages, MessageGeneratorConfig config) {
    if (config.dropline) {
        messages.add(new Message(2, "aglead", "ag1", drop_line));
    }
    if (config.dropsquare) {
        messages.add(new Message(2, "aglead", "ag1", drop_square));
    }
}

private Set<Message> generateAgLeadMessages() {
    TreeSet<Message> messages = new TreeSet<Message>();
    
    if (!change_message_aglead) {
        return messages;
    }
    
    AgentLeadConfig config = createAgentLeadConfig();
    addMaintainingMessages(messages, config);
    addBrokenMessages(messages, config);
    addSendPositionMessages(messages, config);
    
    change_message_aglead = false;
    return messages;
}

private AgentLeadConfig createAgentLeadConfig() {
    AgentLeadConfig config = new AgentLeadConfig();
    
    config.ag1maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random aglead maintaining(ag1): " + config.ag1maintain);
    config.ag2maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random aglead maintaining(ag2): " + config.ag2maintain);
    config.ag3maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random aglead maintaining(ag3): " + config.ag3maintain);
    config.ag4maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random aglead maintaining(ag4): " + config.ag4maintain);
    
    if (testing_thrusters) {
        config.ag1broken = random_bool_generator.nextBoolean();
        if (all_can_break) {
            config.ag2broken = random_bool_generator.nextBoolean();
            config.ag3broken = random_bool_generator.nextBoolean();
            config.ag4broken = random_bool_generator.nextBoolean();
        }
    }
    
    if (requesting_positions) {
        config.ag1_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 send_position(ag1): " + config.ag1_sendpos);
        config.ag2_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 send_position(ag2): " + config.ag2_sendpos);
        config.ag3_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 send_position(ag3): " + config.ag3_sendpos);
        config.ag4_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 send_position(ag4): " + config.ag4_sendpos);
    }
    
    return config;
}

private void addMaintainingMessages(TreeSet<Message> messages, AgentLeadConfig config) {
    if (config.ag1maintain) {
        messages.add(new Message(1, "ag1", "aglead", ag1_maintaining));
    }
    if (config.ag2maintain) {
        messages.add(new Message(1, "ag2", "aglead", ag2_maintaining));
    }
    if (config.ag3maintain) {
        messages.add(new Message(1, "ag3", "aglead", ag3_maintaining));
    }
    if (config.ag4maintain) {
        messages.add(new Message(1, "ag4", "aglead", ag4_maintaining));
    }
}

private void addBrokenMessages(TreeSet<Message> messages, AgentLeadConfig config) {
    if (config.ag1broken) {
        messages.add(new Message(1, "ag1", "aglead", ag1_ab_broken));
    }
    if (config.ag2broken) {
        messages.add(new Message(1, "ag2", "aglead", ag2_ab_broken));
    }
    if (config.ag3broken) {
        messages.add(new Message(1, "ag3", "aglead", ag3_ab_broken));
    }
    if (config.ag4broken) {
        messages.add(new Message(1, "ag4", "aglead", ag4_ab_broken));
    }
}

private void addSendPositionMessages(TreeSet<Message> messages, AgentLeadConfig config) {
    if (config.ag1_sendpos) {
        messages.add(new Message(2, "ag1", "aglead", send_pos_ag1));
    }
    if (config.ag2_sendpos) {
        messages.add(new Message(2, "ag2", "aglead", send_pos_ag2));
    }
    if (config.ag3_sendpos) {
        messages.add(new Message(2, "ag3", "aglead", send_pos_ag3));
    }
    if (config.ag4_sendpos) {
        messages.add(new Message(2, "ag4", "aglead", send_pos_ag4));
    }
}

// Helper classes to encapsulate configuration data
private static class MessageGeneratorConfig {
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

private static class AgentLeadConfig {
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