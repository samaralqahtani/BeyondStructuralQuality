public Set<Message> generate_messages(String AgName, Action act) {
	TreeSet<Message> messages = new TreeSet<>();

	if ("ag1".equals(agName) && change_message_ag1) {
		generateAg1Messages(messages);
		change_message_ag1 = false;
	} else if ("aglead".equals(agName) && change_message_aglead) {
		generateLeaderMessages(messages);
		change_message_aglead = false;
	}

	return messages;
}

private void generateAg1Messages(Set<Message> messages) {
	boolean sendStartLine = false;
	boolean sendStartSquare = false;
	boolean sendMiddle = false;
	boolean sendLeft = false;
	boolean sendRight = false;
	boolean sendTopLeft = false;
	boolean sendTopRight = false;
	boolean sendBottomLeft = false;
	boolean sendBottomRight = false;
	boolean dropLine = false;
	boolean dropSquare = false;

	if (testing_movement) {
		if (requesting_positions) {
			if (formation_line) {
				sendMiddle = randomBoolean("Random ag1 position(middle): ");
				if (allpositions) {
					sendLeft = randomBoolean("Random ag1 position(left): ");
					sendRight = randomBoolean("Random ag1 position(right): ");
				}
			}

			if (formation_square) {
				sendTopLeft = randomBoolean(null);
				if (allpositions) {
					sendTopRight = randomBoolean(null);
					sendBottomLeft = randomBoolean(null);
					sendBottomRight = randomBoolean(null);
				}
			}
		}

		if (requesting_formation) {
			if (formation_line) {
				sendStartLine =
						randomBoolean("Random ag1 assume_formation(line): ");
			}
			if (formation_square) {
				sendStartSquare = randomBoolean(null);
			}
		}
	}

	if (changing_formations) {
		dropLine = randomBoolean("Random ag1 drop_formation(line): ");
		dropSquare = randomBoolean("Random ag1 drop_formation(square): ");
	}

	addMessageIf(messages, sendStartLine, EASSAgent.PERFORM,
			"aglead", "ag1", assuming_formation_line);
	addMessageIf(messages, sendStartSquare, 2,
			"aglead", "ag1", assuming_formation_square);
	addMessageIf(messages, sendMiddle, 1,
			"aglead", "ag1", middle_pos);
	addMessageIf(messages, sendLeft, 1,
			"aglead", "ag1", left_pos);
	addMessageIf(messages, sendRight, 1,
			"aglead", "ag1", right_pos);
	addMessageIf(messages, sendTopLeft, 1,
			"aglead", "ag1", topleft_pos);
	addMessageIf(messages, sendTopRight, 1,
			"aglead", "ag1", topright_pos);
	addMessageIf(messages, sendBottomLeft, 1,
			"aglead", "ag1", bottomleft_pos);
	addMessageIf(messages, sendBottomRight, 1,
			"aglead", "ag1", bottomright_pos);
	addMessageIf(messages, dropLine, 2,
			"aglead", "ag1", drop_line);
	addMessageIf(messages, dropSquare, 2,
			"aglead", "ag1", drop_square);
}

private void generateLeaderMessages(Set<Message> messages) {
	String[] agents = {"ag1", "ag2", "ag3", "ag4"};
	Literal[] maintaining = {
			ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining
	};
	Literal[] broken = {
			ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken
	};
	Literal[] sendPosition = {
			send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4
	};

	boolean[] isMaintaining = new boolean[agents.length];
	boolean[] isBroken = new boolean[agents.length];
	boolean[] shouldSendPosition = new boolean[agents.length];

	for (int i = 0; i < agents.length; i++) {
		isMaintaining[i] = randomBoolean(
				"Random aglead maintaining(" + agents[i] + "): ");
	}

	if (testing_thrusters) {
		isBroken[0] = randomBoolean(null);
		if (all_can_break) {
			for (int i = 1; i < agents.length; i++) {
				isBroken[i] = randomBoolean(null);
			}
		}
	}

	if (requesting_positions) {
		for (int i = 0; i < agents.length; i++) {
			shouldSendPosition[i] = randomBoolean(
					"Random ag1 send_position(" + agents[i] + "): ");
		}
	}

	for (int i = 0; i < agents.length; i++) {
		addMessageIf(messages, isMaintaining[i], 1,
				agents[i], "aglead", maintaining[i]);
	}

	for (int i = 0; i < agents.length; i++) {
		addMessageIf(messages, isBroken[i], 1,
				agents[i], "aglead", broken[i]);
	}

	for (int i = 0; i < agents.length; i++) {
		addMessageIf(messages, shouldSendPosition[i], 2,
				agents[i], "aglead", sendPosition[i]);
	}
}

private boolean randomBoolean(String logMessage) {
	boolean value = random_bool_generator.nextBoolean();
	if (logMessage != null) {
		AJPFLogger.info(
				"eass.verification.leo.LEOVerificationEnvironment",
				logMessage + value);
	}
	return value;
}

private void addMessageIf(
		Set<Message> messages,
		boolean condition,
		int performative,
		String sender,
		String receiver,
		Literal content) {
	if (condition) {
		messages.add(new Message(
				performative, sender, receiver, content));
	}
}