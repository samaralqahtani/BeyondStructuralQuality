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
    
    MessageGeneratorContext context = new MessageGeneratorContext();
    
    if (testing_movement) {
        processMovementRequests(context);
    }
                    
    if (changing_formations) {
        context.dropline = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(line): " + context.dropline);
        context.dropsquare = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(square): " + context.dropsquare);
    }
    
    addAg1Messages(messages, context);
    change_message_ag1 = false;
}

private void processMovementRequests(MessageGeneratorContext context) {
    if (requesting_positions) {
        if (formation_line) {
            context.send_middle = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(middle): " + context.send_middle);
            if (allpositions) {
                context.send_left = random_bool_generator.nextBoolean();
                AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(left): " + context.send_left);
                context.send_right = random_bool_generator.nextBoolean();                            
                AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(right): " + context.send_right);
            }
        }
        if (formation_square) {
            context.send_topleft = random_bool_generator.nextBoolean();
            if (allpositions) {
                context.send_topright = random_bool_generator.nextBoolean();
                context.send_bottomleft = random_bool_generator.nextBoolean();    
                context.send_bottomright = random_bool_generator.nextBoolean();                            
            }
        }
    }
    if (requesting_formation) {
        if (formation_line) {
            context.send_start_line = random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 assume_formation(line): " + context.send_start_line);
        }
        if (formation_square) {
            context.send_start_square = random_bool_generator.nextBoolean();
        }
    }
}

private void addAg1Messages(TreeSet<Message> messages, MessageGeneratorContext context) {
    if (context.send_start_line) {
        messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    }
    if (context.send_start_square) {
        messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
    }
    if (context.send_middle) {
        messages.add(new Message(1, "aglead", "ag1", middle_pos));
    }
    if (context.send_left) {
        messages.add(new Message(1, "aglead", "ag1", left_pos));
    }
    if (context.send_right) {
        messages.add(new Message(1, "aglead", "ag1", right_pos));
    }
    if (context.send_topleft) {
        messages.add(new Message(1, "aglead", "ag1", topleft_pos));
    }
    if (context.send_topright) {
        messages.add(new Message(1, "aglead", "ag1", topright_pos));
    }
    if (context.send_bottomleft) {
        messages.add(new Message(1, "aglead", "ag1", bottomleft_pos));
    }
    if (context.send_bottomright) {
        messages.add(new Message(1, "aglead", "ag1", bottomright_pos));
    }
    if (context.send_none) {
        messages.add(new Message(1, "aglead", "ag1", none_pos));
    }
    if (context.dropline) {
        messages.add(new Message(2, "aglead", "ag1", drop_line));
    }
    if (context.dropsquare) {
        messages.add(new Message(2, "aglead", "ag1", drop_square));
    }
}

private void generateAgLeadMessages(TreeSet<Message> messages) {
    if (!change_message_aglead) {
        return;
    }
    
    AgLeadMessageContext context = new AgLeadMessageContext();
    
    context.ag1maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random aglead maintaining(ag1): " + context.ag1maintain);
    context.ag2maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random aglead maintaining(ag2): " + context.ag2maintain);
    context.ag3maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random aglead maintaining(ag3): " + context.ag3maintain);
    context.ag4maintain = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random aglead maintaining(ag4): " + context.ag4maintain);
    
    processBrokenStates(context);
    processSendPositionStates(context);
    
    addAgLeadMessages(messages, context);
    change_message_aglead = false;
}

private void processBrokenStates(AgLeadMessageContext context) {
    if (testing_thrusters) {
        context.ag1broken = random_bool_generator.nextBoolean();
        if (all_can_break) {
            context.ag2broken = random_bool_generator.nextBoolean();
            context.ag3broken = random_bool_generator.nextBoolean();
            context.ag4broken = random_bool_generator.nextBoolean();
        }
    }
}

private void processSendPositionStates(AgLeadMessageContext context) {
    if (requesting_positions) {
        context.ag1_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 send_position(ag1): " + context.ag1_sendpos);
        context.ag2_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 send_position(ag2): " + context.ag2_sendpos);
        context.ag3_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 send_position(ag3): " + context.ag3_sendpos);
        context.ag4_sendpos = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 send_position(ag4): " + context.ag4_sendpos);
    }
}

private void addAgLeadMessages(TreeSet<Message> messages, AgLeadMessageContext context) {
    if (context.ag1maintain) {
        messages.add(new Message(1, "ag1", "aglead", ag1_maintaining));
    }
    if (context.ag2maintain) {
        messages.add(new Message(1, "ag2", "aglead", ag2_maintaining));
    }
    if (context.ag3maintain) {
        messages.add(new Message(1, "ag3", "aglead", ag3_maintaining));
    }
    if (context.ag4maintain) {
        messages.add(new Message(1, "ag4", "aglead", ag4_maintaining));
    }
    if (context.ag1broken) {
        messages.add(new Message(1, "ag1", "aglead", ag1_ab_broken));
    }
    if (context.ag2broken) {
        messages.add(new Message(1, "ag2", "aglead", ag2_ab_broken));
    }
    if (context.ag3broken) {
        messages.add(new Message(1, "ag3", "aglead", ag3_ab_broken));
    }
    if (context.ag4broken) {
        messages.add(new Message(1, "ag4", "aglead", ag4_ab_broken));
    }
    if (context.ag1_sendpos) {
        messages.add(new Message(2, "ag1", "aglead", send_pos_ag1));
    }
    if (context.ag2_sendpos) {
        messages.add(new Message(2, "ag2", "aglead", send_pos_ag2));
    }
    if (context.ag3_sendpos) {
        messages.add(new Message(2, "ag3", "aglead", send_pos_ag3));
    }
    if (context.ag4_sendpos) {
        messages.add(new Message(2, "ag4", "aglead", send_pos_ag4));
    }
}

// Context classes to encapsulate state
private static class MessageGeneratorContext {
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

private static class AgLeadMessageContext {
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