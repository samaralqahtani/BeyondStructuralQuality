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
        if (requesting_positions) {
            send_middle = generateAndLogPosition("middle", formation_line);
            if (allpositions) {
                send_left = generateAndLogPosition("left", true);
                send_right = generateAndLogPosition("right", true);
            }
            
            if (formation_square) {
                send_topleft = generateAndLogPosition("topleft", true);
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
    
    if (changing_formations) {
        dropline = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 drop_formation(line): " + dropline);
        dropsquare = random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
            "Random ag1 drop_formation(square): " + dropsquare);
    }
    
    addFormationMessages(messages, send_start_line, send_start_square, send_middle,
        send_left, send_right, send_topleft, send_topright, send_bottomleft, 
        send_bottomright, send_none, dropline, dropsquare);
    
    return messages;
}

private boolean generateAndLogPosition(String position, boolean shouldGenerate) {
    if (!shouldGenerate) return false;
    boolean result = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 position(" + position + "): " + result);
    return result;
}

private void addFormationMessages(TreeSet<Message> messages, boolean send_start_line, 
        boolean send_start_square, boolean send_middle, boolean send_left, boolean send_right,
        boolean send_topleft, boolean send_topright, boolean send_bottomleft, 
        boolean send_bottomright, boolean send_none, boolean dropline, boolean dropsquare) {
    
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

private Set<Message> generateAgLeadMessages() {
    TreeSet<Message> messages = new TreeSet<Message>();
    
    boolean ag1maintain = generateAndLogMaintaining("ag1");
    boolean ag2maintain = generateAndLogMaintaining("ag2");
    boolean ag3maintain = generateAndLogMaintaining("ag3");
    boolean ag4maintain = generateAndLogMaintaining("ag4");
    
    boolean ag1broken = false;
    boolean ag2broken = false;
    boolean ag3broken = false;
    boolean ag4broken = false;
    
    if (testing_thrusters) {
        ag1broken = random_bool_generator.nextBoolean();
        if (all_can_break) {
            ag2broken = random_bool_generator.nextBoolean();
            ag3broken = random_bool_generator.nextBoolean();
            ag4broken = random_bool_generator.nextBoolean();
        }
    }
    
    boolean[] sendPositions = generateSendPositions();
    boolean ag1_sendpos = sendPositions[0];
    boolean ag2_sendpos = sendPositions[1];
    boolean ag3_sendpos = sendPositions[2];
    boolean ag4_sendpos = sendPositions[3];
    
    addMaintenanceMessages(messages, ag1maintain, ag2maintain, ag3maintain, ag4maintain);
    addBrokenMessages(messages, ag1broken, ag2broken, ag3broken, ag4broken);
    addSendPositionMessages(messages, ag1_sendpos, ag2_sendpos, ag3_sendpos, ag4_sendpos);
    
    return messages;
}

private boolean generateAndLogMaintaining(String agent) {
    boolean result = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random aglead maintaining(" + agent + "): " + result);
    return result;
}

private boolean[] generateSendPositions() {
    boolean[] results = new boolean[4];
    if (requesting_positions) {
        results[0] = generateAndLogSendPosition("ag1");
        results[1] = generateAndLogSendPosition("ag2");
        results[2] = generateAndLogSendPosition("ag3");
        results[3] = generateAndLogSendPosition("ag4");
    }
    return results;
}

private boolean generateAndLogSendPosition(String agent) {
    boolean result = random_bool_generator.nextBoolean();
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
        "Random ag1 send_position(" + agent + "): " + result);
    return result;
}

private void addMaintenanceMessages(TreeSet<Message> messages, boolean ag1maintain, 
        boolean ag2maintain, boolean ag3maintain, boolean ag4maintain) {
    if (ag1maintain) messages.add(new Message(1, "ag1", "aglead", ag1_maintaining));
    if (ag2maintain) messages.add(new Message(1, "ag2", "aglead", ag2_maintaining));
    if (ag3maintain) messages.add(new Message(1, "ag3", "aglead", ag3_maintaining));
    if (ag4maintain) messages.add(new Message(1, "ag4", "aglead", ag4_maintaining));
}

private void addBrokenMessages(TreeSet<Message> messages, boolean ag1broken, 
        boolean ag2broken, boolean ag3broken, boolean ag4broken) {
    if (ag1broken) messages.add(new Message(1, "ag1", "aglead", ag1_ab_broken));
    if (ag2broken) messages.add(new Message(1, "ag2", "aglead", ag2_ab_broken));
    if (ag3broken) messages.add(new Message(1, "ag3", "aglead", ag3_ab_broken));
    if (ag4broken) messages.add(new Message(1, "ag4", "aglead", ag4_ab_broken));
}

private void addSendPositionMessages(TreeSet<Message> messages, boolean ag1_sendpos, 
        boolean ag2_sendpos, boolean ag3_sendpos, boolean ag4_sendpos) {
    if (ag1_sendpos) messages.add(new Message(2, "ag1", "aglead", send_pos_ag1));
    if (ag2_sendpos) messages.add(new Message(2, "ag2", "aglead", send_pos_ag2));
    if (ag3_sendpos) messages.add(new Message(2, "ag3", "aglead", send_pos_ag3));
    if (ag4_sendpos) messages.add(new Message(2, "ag4", "aglead", send_pos_ag4));
}