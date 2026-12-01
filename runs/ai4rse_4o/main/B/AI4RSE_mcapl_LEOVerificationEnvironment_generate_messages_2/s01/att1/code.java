public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();

    if (agName.equals("ag1") && change_message_ag1) {
        handleAg1Messages(messages);
        change_message_ag1 = false;
    }

    if (agName.equals("aglead") && change_message_aglead) {
        handleAgLeadMessages(messages);
        change_message_aglead = false;
    }

    return messages;
}

private void handleAg1Messages(Set<Message> messages) {
    boolean sendStartLine = false, sendStartSquare = false;
    boolean sendMiddle = false, sendLeft = false, sendRight = false;
    boolean sendTopLeft = false, sendTopRight = false, sendBottomLeft = false, sendBottomRight = false;
    boolean dropLine = false, dropSquare = false;

    if (testing_movement) {
        if (requesting_positions) {
            handleAg1PositionRequests(messages, sendMiddle, sendLeft, sendRight, sendTopLeft, sendTopRight, sendBottomLeft, sendBottomRight);
        }
        if (requesting_formation) {
            sendStartLine = random_bool_generator.nextBoolean();
            logFormationRequest("line", sendStartLine);
            sendStartSquare = random_bool_generator.nextBoolean();
        }
    }

    if (changing_formations) {
        dropLine = random_bool_generator.nextBoolean();
        logFormationDrop("line", dropLine);
        dropSquare = random_bool_generator.nextBoolean();
        logFormationDrop("square", dropSquare);
    }

    addFormationMessages(messages, sendStartLine, sendStartSquare, dropLine, dropSquare);
    addPositionMessages(messages, sendMiddle, sendLeft, sendRight, sendTopLeft, sendTopRight, sendBottomLeft, sendBottomRight);
}

private void handleAg1PositionRequests(Set<Message> messages, boolean sendMiddle, boolean sendLeft, boolean sendRight, boolean sendTopLeft, boolean sendTopRight, boolean sendBottomLeft, boolean sendBottomRight) {
    if (formation_line) {
        sendMiddle = random_bool_generator.nextBoolean();
        logPositionRequest("middle", sendMiddle);
        if (allpositions) {
            sendLeft = random_bool_generator.nextBoolean();
            logPositionRequest("left", sendLeft);
            sendRight = random_bool_generator.nextBoolean();
            logPositionRequest("right", sendRight);
        }
    }

    if (formation_square) {
        sendTopLeft = random_bool_generator.nextBoolean();
        if (allpositions) {
            sendTopRight = random_bool_generator.nextBoolean();
            sendBottomLeft = random_bool_generator.nextBoolean();
            sendBottomRight = random_bool_generator.nextBoolean();
        }
    }
}

private void handleAgLeadMessages(Set<Message> messages) {
    boolean ag1Maintain = random_bool_generator.nextBoolean();
    boolean ag2Maintain = random_bool_generator.nextBoolean();
    boolean ag3Maintain = random_bool_generator.nextBoolean();
    boolean ag4Maintain = random_bool_generator.nextBoolean();
    logMaintenance("ag1", ag1Maintain);
    logMaintenance("ag2", ag2Maintain);
    logMaintenance("ag3", ag3Maintain);
    logMaintenance("ag4", ag4Maintain);

    boolean ag1Broken = false, ag2Broken = false, ag3Broken = false, ag4Broken = false;
    if (testing_thrusters) {
        ag1Broken = random_bool_generator.nextBoolean();
        if (all_can_break) {
            ag2Broken = random_bool_generator.nextBoolean();
            ag3Broken = random_bool_generator.nextBoolean();
            ag4Broken = random_bool_generator.nextBoolean();
        }
    }

    boolean ag1SendPos = false, ag2SendPos = false, ag3SendPos = false, ag4SendPos = false;
    if (requesting_positions) {
        ag1SendPos = random_bool_generator.nextBoolean();
        logPositionRequest("ag1", ag1SendPos);
        ag2SendPos = random_bool_generator.nextBoolean();
        logPositionRequest("ag2", ag2SendPos);
        ag3SendPos = random_bool_generator.nextBoolean();
        logPositionRequest("ag3", ag3SendPos);
        ag4SendPos = random_bool_generator.nextBoolean();
        logPositionRequest("ag4", ag4SendPos);
    }

    addMaintenanceMessages(messages, ag1Maintain, ag2Maintain, ag3Maintain, ag4Maintain);
    addBrokenMessages(messages, ag1Broken, ag2Broken, ag3Broken, ag4Broken);
    addSendPositionMessages(messages, ag1SendPos, ag2SendPos, ag3SendPos, ag4SendPos);
}

private void addFormationMessages(Set<Message> messages, boolean sendStartLine, boolean sendStartSquare, boolean dropLine, boolean dropSquare) {
    if (sendStartLine) messages.add(new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    if (sendStartSquare) messages.add(new Message(2, "aglead", "ag1", assuming_formation_square));
    if (dropLine) messages.add(new Message(2, "aglead", "ag1", drop_line));
    if (dropSquare) messages.add(new Message(2, "aglead", "ag1", drop_square));
}

private void addPositionMessages(Set<Message> messages, boolean sendMiddle, boolean sendLeft, boolean sendRight, boolean sendTopLeft, boolean sendTopRight, boolean sendBottomLeft, boolean sendBottomRight) {
    if (sendMiddle) messages.add(new Message(1, "aglead", "ag1", middle_pos));
    if (sendLeft) messages.add(new Message(1, "aglead", "ag1", left_pos));
    if (sendRight) messages.add(new Message(1, "aglead", "ag1", right_pos));
    if (sendTopLeft) messages.add(new Message(1, "aglead", "ag1", topleft_pos));
    if (sendTopRight) messages.add(new Message(1, "aglead", "ag1", topright_pos));
    if (sendBottomLeft) messages.add(new Message(1, "aglead", "ag1", bottomleft_pos));
    if (sendBottomRight) messages.add(new Message(1, "aglead", "ag1", bottomright_pos));
}

private void addMaintenanceMessages(Set<Message> messages, boolean ag1Maintain, boolean ag2Maintain, boolean ag3Maintain, boolean ag4Maintain) {
    if (ag1Maintain) messages.add(new Message(1, "ag1", "aglead", ag1_maintaining));
    if (ag2Maintain) messages.add(new Message(1, "ag2", "aglead", ag2_maintaining));
    if (ag3Maintain) messages.add(new Message(1, "ag3", "aglead", ag3_maintaining));
    if (ag4Maintain) messages.add(new Message(1, "ag4", "aglead", ag4_maintaining));
}

private void addBrokenMessages(Set<Message> messages, boolean ag1Broken, boolean ag2Broken, boolean ag3Broken, boolean ag4Broken) {
    if (ag1Broken) messages.add(new Message(1, "ag1", "aglead", ag1_ab_broken));
    if (ag2Broken) messages.add(new Message(1, "ag2", "aglead", ag2_ab_broken));
    if (ag3Broken) messages.add(new Message(1, "ag3", "aglead", ag3_ab_broken));
    if (ag4Broken) messages.add(new Message(1, "ag4", "aglead", ag4_ab_broken));
}

private void addSendPositionMessages(Set<Message> messages, boolean ag1SendPos, boolean ag2SendPos, boolean ag3SendPos, boolean ag4SendPos) {
    if (ag1SendPos) messages.add(new Message(2, "ag1", "aglead", send_pos_ag1));
    if (ag2SendPos) messages.add(new Message(2, "ag2", "aglead", send_pos_ag2));
    if (ag3SendPos) messages.add(new Message(2, "ag3", "aglead", send_pos_ag3));
    if (ag4SendPos) messages.add(new Message(2, "ag4", "aglead", send_pos_ag4));
}

private void logFormationRequest(String formation, boolean result) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 assume_formation(" + formation + "): " + result);
}

private void logFormationDrop(String formation, boolean result) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 drop_formation(" + formation + "): " + result);
}

private void logPositionRequest(String position, boolean result) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random ag1 position(" + position + "): " + result);
}

private void logMaintenance(String agent, boolean result) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random aglead maintaining(" + agent + "): " + result);
}