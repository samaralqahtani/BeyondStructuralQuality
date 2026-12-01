public Set<Message> generateMessages(String agName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();

    if ("ag1".equals(agName) && changeMessageAg1) {
        processAgentMessages(messages, "ag1");
        changeMessageAg1 = false;
    }

    if ("aglead".equals(agName) && changeMessageAgLead) {
        processAgentMessages(messages, "aglead");
        changeMessageAgLead = false;
    }

    return messages;
}

private void processAgentMessages(Set<Message> messages, String agent) {
    boolean[] flags = initializeFlags(agent);

    if ("ag1".equals(agent)) {
        handleAg1Logic(flags);
        addAg1Messages(messages, flags);
    } else if ("aglead".equals(agent)) {
        handleAgLeadLogic(flags);
        addAgLeadMessages(messages, flags);
    }
}

private boolean[] initializeFlags(String agent) {
    return "ag1".equals(agent) ? new boolean[11] : new boolean[12]; // Adjust size based on agent type
}

private void handleAg1Logic(boolean[] flags) {
    if (testingMovement) {
        handleMovementLogic(flags, "ag1");
    }
    if (changingFormations) {
        handleFormationChangeLogic(flags, "ag1");
    }
}

private void handleAgLeadLogic(boolean[] flags) {
    initializeAgLeadFlags(flags);
}

private void handleMovementLogic(boolean[] flags, String agent) {
    if (requestingPositions) {
        if (formationLine) {
            flags[0] = randomBoolGenerator.nextBoolean(); // sendMiddle
            logRandomEvent(agent, "position(middle)", flags[0]);
            if (allPositions) {
                flags[1] = randomBoolGenerator.nextBoolean(); // sendLeft
                logRandomEvent(agent, "position(left)", flags[1]);
                flags[2] = randomBoolGenerator.nextBoolean(); // sendRight
                logRandomEvent(agent, "position(right)", flags[2]);
            }
        }
        if (formationSquare) {
            flags[3] = randomBoolGenerator.nextBoolean(); // sendTopLeft
            if (allPositions) {
                flags[4] = randomBoolGenerator.nextBoolean(); // sendTopRight
                flags[5] = randomBoolGenerator.nextBoolean(); // sendBottomLeft
                flags[6] = randomBoolGenerator.nextBoolean(); // sendBottomRight
            }
        }
    }
    if (requestingFormation) {
        if (formationLine) {
            flags[7] = randomBoolGenerator.nextBoolean(); // sendStartLine
            logRandomEvent(agent, "assume_formation(line)", flags[7]);
        }
        if (formationSquare) {
            flags[8] = randomBoolGenerator.nextBoolean(); // sendStartSquare
        }
    }
}

private void handleFormationChangeLogic(boolean[] flags, String agent) {
    flags[9] = randomBoolGenerator.nextBoolean(); // dropLine
    logRandomEvent(agent, "drop_formation(line)", flags[9]);
    flags[10] = randomBoolGenerator.nextBoolean(); // dropSquare
    logRandomEvent(agent, "drop_formation(square)", flags[10]);
}

private void initializeAgLeadFlags(boolean[] flags) {
    for (int i = 0; i < 4; i++) {
        flags[i] = randomBoolGenerator.nextBoolean(); // maintain flags
        logRandomEvent("aglead", "maintaining(ag" + (i + 1) + ")", flags[i]);
    }

    if (testingThrusters) {
        flags[4] = randomBoolGenerator.nextBoolean(); // ag1Broken
        if (allCanBreak) {
            for (int i = 5; i < 8; i++) {
                flags[i] = randomBoolGenerator.nextBoolean(); // ag2Broken, ag3Broken, ag4Broken
            }
        }
    }

    if (requestingPositions) {
        for (int i = 8; i < 12; i++) {
            flags[i] = randomBoolGenerator.nextBoolean(); // sendPos flags
            logRandomEvent("aglead", "send_position(ag" + (i - 7) + ")", flags[i]);
        }
    }
}

private void addAg1Messages(Set<Message> messages, boolean[] flags) {
    addMessageIfTrue(messages, flags[7], new Message(EASSAgent.PERFORM, "aglead", "ag1", assumingFormationLine));
    addMessageIfTrue(messages, flags[8], new Message(2, "aglead", "ag1", assumingFormationSquare));
    addMessageIfTrue(messages, flags[0], new Message(1, "aglead", "ag1", middlePos));
    addMessageIfTrue(messages, flags[1], new Message(1, "aglead", "ag1", leftPos));
    addMessageIfTrue(messages, flags[2], new Message(1, "aglead", "ag1", rightPos));
    addMessageIfTrue(messages, flags[3], new Message(1, "aglead", "ag1", topLeftPos));
    addMessageIfTrue(messages, flags[4], new Message(1, "aglead", "ag1", topRightPos));
    addMessageIfTrue(messages, flags[5], new Message(1, "aglead", "ag1", bottomLeftPos));
    addMessageIfTrue(messages, flags[6], new Message(1, "aglead", "ag1", bottomRightPos));
    addMessageIfTrue(messages, flags[9], new Message(2, "aglead", "ag1", dropLine));
    addMessageIfTrue(messages, flags[10], new Message(2, "aglead", "ag1", dropSquare));
}

private void addAgLeadMessages(Set<Message> messages, boolean[] flags) {
    for (int i = 0; i < 4; i++) {
        addMessageIfTrue(messages, flags[i], new Message(1, "ag" + (i + 1), "aglead", getMaintainingMessage(i)));
        addMessageIfTrue(messages, flags[i + 4], new Message(1, "ag" + (i + 1), "aglead", getBrokenMessage(i)));
        addMessageIfTrue(messages, flags[i + 8], new Message(2, "ag" + (i + 1), "aglead", getSendPosMessage(i)));
    }
}

private void addMessageIfTrue(Set<Message> messages, boolean condition, Message message) {
    if (condition) {
        messages.add(message);
    }
}

private void logRandomEvent(String agent, String event, boolean value) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random " + agent + " " + event + ": " + value);
}

private String getMaintainingMessage(int index) {
    return switch (index) {
        case 0 -> ag1Maintaining;
        case 1 -> ag2Maintaining;
        case 2 -> ag3Maintaining;
        case 3 -> ag4Maintaining;
        default -> throw new IllegalArgumentException("Invalid agent index");
    };
}

private String getBrokenMessage(int index) {
    return switch (index) {
        case 0 -> ag1AbBroken;
        case 1 -> ag2AbBroken;
        case 2 -> ag3AbBroken;
        case 3 -> ag4AbBroken;
        default -> throw new IllegalArgumentException("Invalid agent index");
    };
}

private String getSendPosMessage(int index) {
    return switch (index) {
        case 0 -> sendPosAg1;
        case 1 -> sendPosAg2;
        case 2 -> sendPosAg3;
        case 3 -> sendPosAg4;
        default -> throw new IllegalArgumentException("Invalid agent index");
    };
}