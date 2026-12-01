public Set<Message> generateMessages(String agentName, Action action) {
    TreeSet<Message> messages = new TreeSet<>();

    if ("ag1".equals(agentName) && changeMessageAg1) {
        handleAg1Messages(messages);
        changeMessageAg1 = false;
    }

    if ("aglead".equals(agentName) && changeMessageAgLead) {
        handleAgLeadMessages(messages);
        changeMessageAgLead = false;
    }

    return messages;
}

private void handleAg1Messages(Set<Message> messages) {
    boolean sendStartLine = false, sendStartSquare = false, sendMiddle = false;
    boolean sendLeft = false, sendRight = false, sendTopLeft = false, sendTopRight = false;
    boolean sendBottomLeft = false, sendBottomRight = false, dropLine = false, dropSquare = false;

    if (testingMovement) {
        if (requestingPositions) {
            sendMiddle = handleFormationLine(messages, sendMiddle);
            handleFormationSquare(messages);
        }
        if (requestingFormation) {
            sendStartLine = randomBool();
            logInfo("Random ag1 assume_formation(line): " + sendStartLine);
            sendStartSquare = randomBool();
        }
    }

    if (changingFormations) {
        dropLine = randomBool();
        logInfo("Random ag1 drop_formation(line): " + dropLine);
        dropSquare = randomBool();
        logInfo("Random ag1 drop_formation(square): " + dropSquare);
    }

    addMessageIfTrue(messages, sendStartLine, new Message(EASSAgent.PERFORM, "aglead", "ag1", assumingFormationLine));
    addMessageIfTrue(messages, sendStartSquare, new Message(2, "aglead", "ag1", assumingFormationSquare));
    addPositionMessages(messages, sendMiddle, sendLeft, sendRight, sendTopLeft, sendTopRight, sendBottomLeft, sendBottomRight);
    addMessageIfTrue(messages, dropLine, new Message(2, "aglead", "ag1", dropLine));
    addMessageIfTrue(messages, dropSquare, new Message(2, "aglead", "ag1", dropSquare));
}

private boolean handleFormationLine(Set<Message> messages, boolean sendMiddle) {
    if (formationLine) {
        sendMiddle = randomBool();
        logInfo("Random ag1 position(middle): " + sendMiddle);
        if (allPositions) {
            addPositionLogs("left", "right");
        }
    }
    return sendMiddle;
}

private void handleFormationSquare(Set<Message> messages) {
    if (formationSquare) {
        boolean sendTopLeft = randomBool();
        if (allPositions) {
            addPositionLogs("topright", "bottomleft", "bottomright");
        }
    }
}

private void handleAgLeadMessages(Set<Message> messages) {
    boolean[] maintainStates = new boolean[4];
    boolean[] brokenStates = new boolean[4];
    boolean[] sendPosStates = new boolean[4];

    for (int i = 0; i < 4; i++) {
        maintainStates[i] = randomBool();
        logInfo("Random aglead maintaining(ag" + (i + 1) + "): " + maintainStates[i]);
    }

    if (testingThrusters) {
        brokenStates[0] = randomBool();
        if (allCanBreak) {
            for (int i = 1; i < 4; i++) {
                brokenStates[i] = randomBool();
            }
        }
    }

    if (requestingPositions) {
        for (int i = 0; i < 4; i++) {
            sendPosStates[i] = randomBool();
            logInfo("Random aglead send_position(ag" + (i + 1) + "): " + sendPosStates[i]);
        }
    }

    addAgentMessages(messages, maintainStates, brokenStates, sendPosStates);
}

private void addAgentMessages(Set<Message> messages, boolean[] maintainStates, boolean[] brokenStates, boolean[] sendPosStates) {
    for (int i = 0; i < 4; i++) {
        String agent = "ag" + (i + 1);
        addMessageIfTrue(messages, maintainStates[i], new Message(1, agent, "aglead", getMaintainingAction(agent)));
        addMessageIfTrue(messages, brokenStates[i], new Message(1, agent, "aglead", getBrokenAction(agent)));
        addMessageIfTrue(messages, sendPosStates[i], new Message(2, agent, "aglead", getSendPosAction(agent)));
    }
}

private void addPositionMessages(Set<Message> messages, boolean... positions) {
    String[] positionActions = {middlePos, leftPos, rightPos, topLeftPos, topRightPos, bottomLeftPos, bottomRightPos};
    for (int i = 0; i < positions.length; i++) {
        addMessageIfTrue(messages, positions[i], new Message(1, "aglead", "ag1", positionActions[i]));
    }
}

private void addMessageIfTrue(Set<Message> messages, boolean condition, Message message) {
    if (condition) {
        messages.add(message);
    }
}

private void addPositionLogs(String... positions) {
    for (String position : positions) {
        boolean value = randomBool();
        logInfo("Random ag1 position(" + position + "): " + value);
    }
}

private String getMaintainingAction(String agent) {
    return agent + "_maintaining";
}

private String getBrokenAction(String agent) {
    return agent + "_ab_broken";
}

private String getSendPosAction(String agent) {
    return "send_pos_" + agent;
}

private boolean randomBool() {
    return randomBoolGenerator.nextBoolean();
}

private void logInfo(String message) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", message);
}