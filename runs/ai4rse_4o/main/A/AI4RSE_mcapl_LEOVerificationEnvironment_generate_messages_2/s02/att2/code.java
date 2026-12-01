public Set<Message> generateMessages(String agName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();

    if ("ag1".equals(agName) && changeMessageAg1) {
        processAg1Messages(messages);
        changeMessageAg1 = false;
    }

    if ("aglead".equals(agName) && changeMessageAgLead) {
        processAgLeadMessages(messages);
        changeMessageAgLead = false;
    }

    return messages;
}

private void processAg1Messages(Set<Message> messages) {
    boolean[] ag1Flags = initializeAg1Flags();

    if (testingMovement) {
        handleAg1Movement(ag1Flags);
    }

    if (changingFormations) {
        handleAg1FormationChanges(ag1Flags);
    }

    addAg1Messages(messages, ag1Flags);
}

private boolean[] initializeAg1Flags() {
    return new boolean[10]; // Array to hold all flags for ag1
}

private void handleAg1Movement(boolean[] flags) {
    if (requestingPositions) {
        handleAg1PositionRequests(flags);
    }
    if (requestingFormation) {
        handleAg1FormationRequests(flags);
    }
}

private void handleAg1PositionRequests(boolean[] flags) {
    if (formationLine) {
        flags[0] = randomBoolGenerator.nextBoolean(); // sendMiddle
        logRandomEvent("position(middle)", flags[0]);
        if (allPositions) {
            flags[1] = randomBoolGenerator.nextBoolean(); // sendLeft
            logRandomEvent("position(left)", flags[1]);
            flags[2] = randomBoolGenerator.nextBoolean(); // sendRight
            logRandomEvent("position(right)", flags[2]);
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

private void handleAg1FormationRequests(boolean[] flags) {
    if (formationLine) {
        flags[7] = randomBoolGenerator.nextBoolean(); // sendStartLine
        logRandomEvent("assume_formation(line)", flags[7]);
    }
    if (formationSquare) {
        flags[8] = randomBoolGenerator.nextBoolean(); // sendStartSquare
    }
}

private void handleAg1FormationChanges(boolean[] flags) {
    flags[9] = randomBoolGenerator.nextBoolean(); // dropLine
    logRandomEvent("drop_formation(line)", flags[9]);
    flags[10] = randomBoolGenerator.nextBoolean(); // dropSquare
    logRandomEvent("drop_formation(square)", flags[10]);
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

private void processAgLeadMessages(Set<Message> messages) {
    boolean[] maintain = new boolean[4];
    boolean[] broken = new boolean[4];
    boolean[] sendPos = new boolean[4];

    initializeAgLeadFlags(maintain, broken, sendPos);

    addAgLeadMessages(messages, maintain, broken, sendPos);
}

private void initializeAgLeadFlags(boolean[] maintain, boolean[] broken, boolean[] sendPos) {
    for (int i = 0; i < 4; i++) {
        maintain[i] = randomBoolGenerator.nextBoolean();
        logRandomEvent("maintaining(ag" + (i + 1) + ")", maintain[i]);
    }

    if (testingThrusters) {
        broken[0] = randomBoolGenerator.nextBoolean();
        if (allCanBreak) {
            for (int i = 1; i < 4; i++) {
                broken[i] = randomBoolGenerator.nextBoolean();
            }
        }
    }

    if (requestingPositions) {
        for (int i = 0; i < 4; i++) {
            sendPos[i] = randomBoolGenerator.nextBoolean();
            logRandomEvent("send_position(ag" + (i + 1) + ")", sendPos[i]);
        }
    }
}

private void addAgLeadMessages(Set<Message> messages, boolean[] maintain, boolean[] broken, boolean[] sendPos) {
    for (int i = 0; i < 4; i++) {
        addMessageIfTrue(messages, maintain[i], new Message(1, "ag" + (i + 1), "aglead", getMaintainingMessage(i)));
        addMessageIfTrue(messages, broken[i], new Message(1, "ag" + (i + 1), "aglead", getBrokenMessage(i)));
        addMessageIfTrue(messages, sendPos[i], new Message(2, "ag" + (i + 1), "aglead", getSendPosMessage(i)));
    }
}

private void addMessageIfTrue(Set<Message> messages, boolean condition, Message message) {
    if (condition) {
        messages.add(message);
    }
}

private void logRandomEvent(String event, boolean value) {
    AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random " + event + ": " + value);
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