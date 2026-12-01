public Set<Message> generate_messages(String AgName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();

    if (agName.equals("ag1") && change_message_ag1) {
        processAg1Messages(messages);
        change_message_ag1 = false;
    }

    if (agName.equals("aglead") && change_message_aglead) {
        processAgLeadMessages(messages);
        change_message_aglead = false;
    }

    return messages;
}

private void processAg1Messages(Set<Message> messages) {
    Ag1Flags flags = new Ag1Flags();

    if (testing_movement) {
        handleAg1TestingMovement(flags);
    }

    if (changing_formations) {
        handleAg1FormationChange(flags);
    }

    addAg1Messages(messages, flags);
}

private void handleAg1TestingMovement(Ag1Flags flags) {
    if (requesting_positions) {
        handleAg1PositionRequests(flags);
    }
    if (requesting_formation) {
        handleAg1FormationRequests(flags);
    }
}

private void handleAg1PositionRequests(Ag1Flags flags) {
    if (formation_line) {
        flags.sendMiddle = randomBool();
        logRandomFlag("Random ag1 position(middle): ", flags.sendMiddle);
        if (allpositions) {
            flags.sendLeft = randomBool();
            logRandomFlag("Random ag1 position(left): ", flags.sendLeft);
            flags.sendRight = randomBool();
            logRandomFlag("Random ag1 position(right): ", flags.sendRight);
        }
    }
    if (formation_square) {
        flags.sendTopLeft = randomBool();
        if (allpositions) {
            flags.sendTopRight = randomBool();
            flags.sendBottomLeft = randomBool();
            flags.sendBottomRight = randomBool();
        }
    }
}

private void handleAg1FormationRequests(Ag1Flags flags) {
    if (formation_line) {
        flags.sendStartLine = randomBool();
        logRandomFlag("Random ag1 assume_formation(line): ", flags.sendStartLine);
    }
    if (formation_square) {
        flags.sendStartSquare = randomBool();
    }
}

private void handleAg1FormationChange(Ag1Flags flags) {
    flags.dropLine = randomBool();
    logRandomFlag("Random ag1 drop_formation(line): ", flags.dropLine);
    flags.dropSquare = randomBool();
    logRandomFlag("Random ag1 drop_formation(square): ", flags.dropSquare);
}

private void addAg1Messages(Set<Message> messages, Ag1Flags flags) {
    addMessageIfTrue(messages, flags.sendStartLine, new Message(EASSAgent.PERFORM, "aglead", "ag1", assuming_formation_line));
    addMessageIfTrue(messages, flags.sendStartSquare, new Message(2, "aglead", "ag1", assuming_formation_square));
    addMessageIfTrue(messages, flags.sendMiddle, new Message(1, "aglead", "ag1", middle_pos));
    addMessageIfTrue(messages, flags.sendLeft, new Message(1, "aglead", "ag1", left_pos));
    addMessageIfTrue(messages, flags.sendRight, new Message(1, "aglead", "ag1", right_pos));
    addMessageIfTrue(messages, flags.sendTopLeft, new Message(1, "aglead", "ag1", topleft_pos));
    addMessageIfTrue(messages, flags.sendTopRight, new Message(1, "aglead", "ag1", topright_pos));
    addMessageIfTrue(messages, flags.sendBottomLeft, new Message(1, "aglead", "ag1", bottomleft_pos));
    addMessageIfTrue(messages, flags.sendBottomRight, new Message(1, "aglead", "ag1", bottomright_pos));
    addMessageIfTrue(messages, flags.dropLine, new Message(2, "aglead", "ag1", drop_line));
    addMessageIfTrue(messages, flags.dropSquare, new Message(2, "aglead", "ag1", drop_square));
}

private void processAgLeadMessages(Set<Message> messages) {
    AgLeadFlags flags = new AgLeadFlags();

    handleAgLeadMaintenance(flags);
    handleAgLeadThrusterTesting(flags);
    handleAgLeadPositionRequests(flags);

    addAgLeadMessages(messages, flags);
}

private void handleAgLeadMaintenance(AgLeadFlags flags) {
    flags.ag1Maintain = randomBool();
    logRandomFlag("Random aglead maintaining(ag1): ", flags.ag1Maintain);
    flags.ag2Maintain = randomBool();
    logRandomFlag("Random aglead maintaining(ag2): ", flags.ag2Maintain);
    flags.ag3Maintain = randomBool();
    logRandomFlag("Random aglead maintaining(ag3): ", flags.ag3Maintain);
    flags.ag4Maintain = randomBool();
    logRandomFlag("Random aglead maintaining(ag4): ", flags.ag4Maintain);
}

private void handleAgLeadThrusterTesting(AgLeadFlags flags) {
    if (testing_thrusters) {
        flags.ag1Broken = randomBool();
        if (all_can_break) {
            flags.ag2Broken = randomBool();
            flags.ag3Broken = randomBool();
            flags.ag4Broken = randomBool();
        }
    }
}

private void handleAgLeadPositionRequests(AgLeadFlags flags) {
    if (requesting_positions) {
        flags.ag1SendPos = randomBool();
        logRandomFlag("Random aglead send_position(ag1): ", flags.ag1SendPos);
        flags.ag2SendPos = randomBool();
        logRandomFlag("Random aglead send_position(ag2): ", flags.ag2SendPos);
        flags.ag3SendPos = randomBool();
        logRandomFlag("Random aglead send_position(ag3): ", flags.ag3SendPos);
        flags.ag4SendPos = randomBool();
        logRandomFlag("Random aglead send_position(ag4): ", flags.ag4SendPos);
    }
}

private void addAgLeadMessages(Set<Message> messages, AgLeadFlags flags) {
    addMessageIfTrue(messages, flags.ag1Maintain, new Message(1, "ag1", "aglead", ag1_maintaining));
    addMessageIfTrue(messages, flags.ag2Maintain, new Message(1, "ag2", "aglead", ag2_maintaining));
    addMessageIfTrue(messages, flags.ag3Maintain, new Message(1, "ag3", "aglead", ag3_maintaining));
    addMessageIfTrue(messages, flags.ag4Maintain, new Message(1, "ag4", "aglead", ag4_maintaining));
    addMessageIfTrue(messages, flags.ag1Broken, new Message(1, "ag1", "aglead", ag1_ab_broken));
    addMessageIfTrue(messages, flags.ag2Broken, new Message(1, "ag2", "aglead", ag2_ab_broken));
    addMessageIfTrue(messages, flags.ag3Broken, new Message(1, "ag3", "aglead", ag3_ab_broken));
    addMessageIfTrue(messages, flags.ag4Broken, new Message(1, "ag4", "aglead", ag4_ab_broken));
    addMessageIfTrue(messages, flags.ag1SendPos, new Message(2, "ag1", "aglead", send_pos_ag1));
    addMessageIfTrue(messages, flags.ag2SendPos, new Message(2, "ag2", "aglead", send_pos_ag2));
    addMessageIfTrue(messages, flags.ag3SendPos, new Message(2, "ag3", "aglead", send_pos_ag3));
    addMessageIfTrue(messages, flags.ag4SendPos, new Message(2, "ag4", "aglead", send_pos_ag4));
}

private void addMessageIfTrue(Set<Message> messages, boolean condition, Message message) {
    if (condition) {
        messages.add(message);
    }
}

private boolean randomBool() {
    return random_bool_generator.nextBoolean();
}

private void logRandomFlag(String message, boolean flag) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", message + flag);
}

private static class Ag1Flags {
    boolean sendMiddle, sendLeft, sendRight, sendTopLeft, sendTopRight, sendBottomLeft, sendBottomRight;
    boolean sendStartLine, sendStartSquare, dropLine, dropSquare;
}

private static class AgLeadFlags {
    boolean ag1Maintain, ag2Maintain, ag3Maintain, ag4Maintain;
    boolean ag1Broken, ag2Broken, ag3Broken, ag4Broken;
    boolean ag1SendPos, ag2SendPos, ag3SendPos, ag4SendPos;
}