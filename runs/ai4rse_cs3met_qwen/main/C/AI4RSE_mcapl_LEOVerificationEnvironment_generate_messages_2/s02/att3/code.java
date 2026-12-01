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
    
    Ag1MessageState state = new Ag1MessageState();
    
    if (testing_movement) {
        state.handleMovement(this);
    }
    
    if (changing_formations) {
        state.handleFormationChanges(this);
    }
    
    state.addMessagesTo(messages);
    change_message_ag1 = false;
}

private void handleAgLeadMessages(TreeSet<Message> messages) {
    if (!change_message_aglead) {
        return;
    }
    
    AgLeadMessageState state = new AgLeadMessageState();
    state.generateRandomValues(this);
    state.addMessagesTo(messages);
    change_message_aglead = false;
}

private static class Ag1MessageState {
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

    void handleMovement(LEOVerificationEnvironment env) {
        handlePositionRequests(env);
        handleFormationRequests(env);
    }

    private void handlePositionRequests(LEOVerificationEnvironment env) {
        if (env.requesting_positions) {
            if (env.formation_line) {
                send_middle = env.random_bool_generator.nextBoolean();
                AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                               "Random ag1 position(middle): " + send_middle);
                if (env.allpositions) {
                    send_left = env.random_bool_generator.nextBoolean();
                    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                                   "Random ag1 position(left): " + send_left);
                    send_right = env.random_bool_generator.nextBoolean();                            
                    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                                   "Random ag1 position(right): " + send_right);
                }
            }
            if (env.formation_square) {
                send_topleft = env.random_bool_generator.nextBoolean();
                if (env.allpositions) {
                    send_topright = env.random_bool_generator.nextBoolean();
                    send_bottomleft = env.random_bool_generator.nextBoolean();    
                    send_bottomright = env.random_bool_generator.nextBoolean();                            
                }
            }
        }
    }

    private void handleFormationRequests(LEOVerificationEnvironment env) {
        if (env.requesting_formation) {
            if (env.formation_line) {
                send_start_line = env.random_bool_generator.nextBoolean();
                AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                               "Random ag1 assume_formation(line): " + send_start_line);
            }
            if (env.formation_square) {
                send_start_square = env.random_bool_generator.nextBoolean();
            }
        }
    }

    void handleFormationChanges(LEOVerificationEnvironment env) {
        dropline = env.random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random ag1 drop_formation(line): " + dropline);
        dropsquare = env.random_bool_generator.nextBoolean();
        AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                       "Random ag1 drop_formation(square): " + dropsquare);
    }

    void addMessagesTo(TreeSet<Message> messages) {
        addFormationMessages(messages);
        addPositionMessages(messages);
        addDropMessages(messages);
    }

    private void addFormationMessages(TreeSet<Message> messages) {
        if (send_start_line) {
            messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
        }
        if (send_start_square) {
            messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
        }
    }

    private void addPositionMessages(TreeSet<Message> messages) {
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
    }

    private void addDropMessages(TreeSet<Message> messages) {
        if (dropline) {
            messages.add(new Message(2, "aglead", "ag1", drop_line));
        }
        if (dropsquare) {
            messages.add(new Message(2, "aglead", "ag1", drop_square));
        }
    }
}

private static class AgLeadMessageState {
    boolean[] maintains = new boolean[4];
    boolean[] brokens = new boolean[4];
    boolean[] sendPositions = new boolean[4];

    void generateRandomValues(LEOVerificationEnvironment env) {
        generateMaintainingStatus(env);
        generateBrokenThrusters(env);
        generateSendPositions(env);
    }

    private void generateMaintainingStatus(LEOVerificationEnvironment env) {
        for (int i = 0; i < 4; i++) {
            maintains[i] = env.random_bool_generator.nextBoolean();
            AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                           "Random aglead maintaining(ag" + (i+1) + "): " + maintains[i]);
        }
    }

    private void generateBrokenThrusters(LEOVerificationEnvironment env) {
        if (env.testing_thrusters) {
            brokens[0] = env.random_bool_generator.nextBoolean();
            if (env.all_can_break) {
                for (int i = 1; i < 4; i++) {
                    brokens[i] = env.random_bool_generator.nextBoolean();
                }
            }
        }
    }

    private void generateSendPositions(LEOVerificationEnvironment env) {
        if (env.requesting_positions) {
            for (int i = 0; i < 4; i++) {
                sendPositions[i] = env.random_bool_generator.nextBoolean();
                AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", 
                               "Random ag1 send_position(ag" + (i+1) + "): " + sendPositions[i]);
            }
        }
    }

    void addMessagesTo(TreeSet<Message> messages) {
        Literal[] maintainingLiterals = {LEOVerificationEnvironment.ag1_maintaining, 
                                        LEOVerificationEnvironment.ag2_maintaining, 
                                        LEOVerificationEnvironment.ag3_maintaining, 
                                        LEOVerificationEnvironment.ag4_maintaining};
        Literal[] brokenLiterals = {LEOVerificationEnvironment.ag1_ab_broken, 
                                   LEOVerificationEnvironment.ag2_ab_broken, 
                                   LEOVerificationEnvironment.ag3_ab_broken, 
                                   LEOVerificationEnvironment.ag4_ab_broken};
        Literal[] sendPosLiterals = {LEOVerificationEnvironment.send_pos_ag1, 
                                    LEOVerificationEnvironment.send_pos_ag2, 
                                    LEOVerificationEnvironment.send_pos_ag3, 
                                    LEOVerificationEnvironment.send_pos_ag4};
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
}