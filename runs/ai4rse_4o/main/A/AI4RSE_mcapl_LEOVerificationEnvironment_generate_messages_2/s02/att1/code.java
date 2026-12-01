public Set<Message> generateMessages(String agName, Action act) {
    TreeSet<Message> messages = new TreeSet<>();

    if ("ag1".equals(agName) && changeMessageAg1) {
        handleAg1Messages(messages);
        changeMessageAg1 = false;
    }

    if ("aglead".equals(agName) && changeMessageAgLead) {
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
        handleAg1PositionRequests();
        handleAg1FormationRequests();
    }

    if (changingFormations) {
        dropLine = randomBoolGenerator.nextBoolean();
        logRandomEvent("drop_formation(line)", dropLine);
        dropSquare = randomBoolGenerator.nextBoolean();
        logRandomEvent("drop_formation(square)", dropSquare);
    }

    addMessageIfTrue(messages, sendStartLine, new Message(EASSAgent.PERFORM, "aglead", "ag1", assumingFormationLine));
    addMessageIfTrue(messages, sendStartSquare, new Message(2, "aglead", "ag1", assumingFormationSquare));
    addPositionMessages(messages, sendMiddle, sendLeft, sendRight, sendTopLeft, sendTopRight, sendBottomLeft, sendBottomRight);
    addMessageIfTrue(messages, dropLine, new Message(2, "aglead", "ag1", dropLine));
    addMessageIfTrue(messages, dropSquare, new Message(2, "aglead", "ag1", dropSquare));
}

private void handleAg1PositionRequests() {
    if (requestingPositions) {
        if (formationLine) {
            sendMiddle = randomBoolGenerator.nextBoolean();
            logRandomEvent("position(middle)", sendMiddle);
            if (allPositions) {
                sendLeft = randomBoolGenerator.nextBoolean();
                logRandomEvent("position(left)", sendLeft);
                sendRight = randomBoolGenerator.nextBoolean();
                logRandomEvent("position(right)", sendRight);
            }
        }
        if (formationSquare) {
            sendTopLeft = randomBoolGenerator.nextBoolean();
            if (allPositions) {
                sendTopRight = randomBoolGenerator.nextBoolean();
                sendBottomLeft = randomBoolGenerator.nextBoolean();
                sendBottomRight = randomBoolGenerator.nextBoolean();
            }
        }
    }
}

private void handleAg1FormationRequests() {
    if (requestingFormation) {
        if (formationLine) {
            sendStartLine = randomBoolGenerator.nextBoolean();
            logRandomEvent("assume_formation(line)", sendStartLine);
        }
        if (formationSquare) {
            sendStartSquare = randomBoolGenerator.nextBoolean();
        }
    }
}

private void handleAgLeadMessages(Set<Message> messages) {
    boolean[] maintain = new boolean[4];
    boolean[] broken = new boolean[4];
    boolean[] sendPos = new boolean[4];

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

    addAgLeadMessages(messages, maintain, broken, sendPos);
}

private void addAgLeadMessages(Set<Message> messages, boolean[] maintain, boolean[] broken, boolean[] sendPos) {
    for (int i = 0; i < 4; i++) {
        if (maintain[i]) {
            messages.add(new Message(1, "ag" + (i + 1), "aglead", getMaintainingMessage(i)));
        }
        if (broken[i]) {
            messages.add(new Message(1, "ag" + (i + 1), "aglead", getBrokenMessage(i)));
        }
        if (sendPos[i]) {
            messages.add(new Message(2, "ag" + (i + 1), "aglead", getSendPosMessage(i)));
        }
    }
}

private void addPositionMessages(Set<Message> messages, boolean sendMiddle, boolean sendLeft, boolean sendRight,
                                  boolean sendTopLeft, boolean sendTopRight, boolean sendBottomLeft, boolean sendBottomRight) {
    addMessageIfTrue(messages, sendMiddle, new Message(1, "aglead", "ag1", middlePos));
    addMessageIfTrue(messages, sendLeft, new Message(1, "aglead", "ag1", leftPos));
    addMessageIfTrue(messages, sendRight, new Message(1, "aglead", "ag1", rightPos));
    addMessageIfTrue(messages, sendTopLeft, new Message(1, "aglead", "ag1", topLeftPos));
    addMessageIfTrue(messages, sendTopRight, new Message(1, "aglead", "ag1", topRightPos));
    addMessageIfTrue(messages, sendBottomLeft, new Message(1, "aglead", "ag1", bottomLeftPos));
    addMessageIfTrue(messages, sendBottomRight, new Message(1, "aglead", "ag1", bottomRightPos));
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