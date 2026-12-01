public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<Message>();
    
    if (agName.equals("ag1") && change_message_ag1) {
        messages.addAll(generateAg1Messages());
        change_message_ag1 = false;
    } else if (agName.equals("aglead") && change_message_aglead) {
        messages.addAll(generateAgLeadMessages());
        change_message_aglead = false;
    }
    
    return messages;
}

private Set<Message> generateAg1Messages() {
    TreeSet<Message> messages = new TreeSet<Message>();
    
    Ag1MessageFlags flags = new Ag1MessageFlags();
    
    if (testing_movement) {
        handleMovementTesting(flags);
    }
    
    if (requesting_formation) {
        handleFormationRequests(flags);
    }
    
    if (changing_formations) {
        handleFormationChanges(flags);
    }
    
    addAg1Messages(messages, flags);
    
    return messages;
}

private void handleMovementTesting(Ag1MessageFlags flags) {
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

private Set<Message> generateAgLeadMessages() {
    TreeSet<Message> messages = new TreeSet<Message>();
    
    AgLeadMessageFlags flags = new AgLeadMessageFlags();
    
    // Handle maintenance flags
    flags.ag1maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random aglead maintaining(ag1): " + flags.ag1maintain);
    flags.ag2maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random aglead maintaining(ag2): " + flags.ag2maintain);
    flags.ag3maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random aglead maintaining(ag3): " + flags.ag3maintain);
    flags.ag4maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random aglead maintaining(ag4): " + flags.ag4maintain);
    
    if (testing_thrusters) {
        handleThrusterTesting(flags);
    }
    
    if (requesting_positions) {
        handlePositionRequests(flags);
    }
    
    addAgLeadMessages(messages, flags);
    
    return messages;
}

private void handleThrusterTesting(AgLeadMessageFlags flags) {
    flags.ag1broken = random_bool_generator.nextBoolean();
    if (all_can_break) {
        flags.ag2broken = random_bool_generator.nextBoolean();
        flags.ag3broken = random_bool_generator.nextBoolean();
        flags.ag4broken = random_bool_generator.nextBoolean();
    }
}

private void handlePositionRequests(AgLeadMessageFlags flags) {
    flags.ag1_sendpos = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 send_position(ag1): " + flags.ag1_sendpos);
    flags.ag2_sendpos = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 send_position(ag2): " + flags.ag2_sendpos);
    flags.ag3_sendpos = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 send_position(ag3): " + flags.ag3_sendpos);
    flags.ag4_sendpos = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 send_position(ag4): " + flags.ag4_sendpos);
}

private void addAgLeadMessages(TreeSet<Message> messages, AgLeadMessageFlags flags) {
    if (flags.ag1maintain) {
        messages.add(new Message(1, "ag1", "aglead", ag1_maintaining));
    }
    if (flags.ag2maintain) {
        messages.add(new Message(1, "ag2", "aglead", ag2_maintaining));
    }
    if (flags.ag3maintain) {
        messages.add(new Message(1, "ag3", "aglead", ag3_maintaining));
    }
    if (flags.ag4maintain) {
        messages.add(new Message(1, "ag4", "aglead", ag4_maintaining));
    }
    if (flags.ag1broken) {
        messages.add(new Message(1, "ag1", "aglead", ag1_ab_broken));
    }
    if (flags.ag2broken) {
        messages.add(new Message(1, "ag2", "aglead", ag2_ab_broken));
    }
    if (flags.ag3broken) {
        messages.add(new Message(1, "ag3", "aglead", ag3_ab_broken));
    }
    if (flags.ag4broken) {
        messages.add(new Message(1, "ag4", "aglead", ag4_ab_broken));
    }
    if (flags.ag1_sendpos) {
        messages.add(new Message(2, "ag1", "aglead", send_pos_ag1));
    }
    if (flags.ag2_sendpos) {
        messages.add(new Message(2, "ag2", "aglead", send_pos_ag2));
    }
    if (flags.ag3_sendpos) {
        messages.add(new Message(2, "ag3", "aglead", send_pos_ag3));
    }
    if (flags.ag4_sendpos) {
        messages.add(new Message(2, "ag4", "aglead", send_pos_ag4));
    }
}

// Helper classes to encapsulate message flags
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