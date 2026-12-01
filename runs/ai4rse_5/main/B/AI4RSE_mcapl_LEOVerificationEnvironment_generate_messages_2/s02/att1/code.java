public Set<Message> generate_messages(String AgName, Action act) {
	TreeSet<Message> messages = new TreeSet<Message>();

	if ("ag1".equals(agName) && change_message_ag1) {
		generateAg1Messages(messages);
		change_message_ag1 = false;
	}

	if ("aglead".equals(agName) && change_message_aglead) {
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

	if (testing_movement) {
		if (requesting_positions) {
			if (formation_line) {
				sendMiddle = randomBoolean(
						"Random ag1 position(middle): ");
				if (allpositions) {
					sendLeft = randomBoolean(
							"Random ag1 position(left): ");
					sendRight = randomBoolean(
							"Random ag1 position(right): ");
				}
			}

			if (formation_square) {
				sendTopLeft = nextBoolean();
				if (allpositions) {
					sendTopRight = nextBoolean();
					sendBottomLeft = nextBoolean();
					sendBottomRight = nextBoolean();
				}
			}
		}

		if (requesting_formation) {
			if (formation_line) {
				sendStartLine = randomBoolean(
						"Random ag1 assume_formation(line): ");
			}
			if (formation_square) {
				sendStartSquare = nextBoolean();
			}
		}
	}

	boolean dropLine = false;
	boolean dropSquare = false;
	if (changing_formations) {
		dropLine = randomBoolean(
				"Random ag1 drop_formation(line): ");
		dropSquare = randomBoolean(
				"Random ag1 drop_formation(square): ");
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
	boolean[] maintaining = randomAgentFlags(
			"Random aglead maintaining(ag");
	boolean[] broken = randomBrokenFlags();
	boolean[] sendPosition = requesting_positions
			? randomAgentFlags("Random ag1 send_position(ag")
			: new boolean[4];

	Literal[] maintainingMessages = {
			ag1_maintaining,
			ag2_maintaining,
			ag3_maintaining,
			ag4_maintaining
	};
	Literal[] brokenMessages = {
			ag1_ab_broken,
			ag2_ab_broken,
			ag3_ab_broken,
			ag4_ab_broken
	};
	Literal[] positionMessages = {
			send_pos_ag1,
			send_pos_ag2,
			send_pos_ag3,
			send_pos_ag4
	};

	addAgentMessages(messages, maintaining, 1, maintainingMessages);
	addAgentMessages(messages, broken, 1, brokenMessages);
	addAgentMessages(messages, sendPosition, 2, positionMessages);
}

private boolean[] randomAgentFlags(String logPrefix) {
	boolean[] flags = new boolean[4];
	for (int i = 0; i < flags.length; i++) {
		flags[i] = randomBoolean(
				logPrefix + (i + 1) + "): ");
	}
	return flags;
}

private boolean[] randomBrokenFlags() {
	boolean[] broken = new boolean[4];
	if (!testing_thrusters) {
		return broken;
	}

	broken[0] = nextBoolean();
	if (all_can_break) {
		for (int i = 1; i < broken.length; i++) {
			broken[i] = nextBoolean();
		}
	}
	return broken;
}

private void addAgentMessages(
		Set<Message> messages,
		boolean[] enabled,
		int performative,
		Literal[] contents) {
	for (int i = 0; i < enabled.length; i++) {
		addMessageIf(messages, enabled[i], performative,
				"ag" + (i + 1), "aglead", contents[i]);
	}
}

private void addMessageIf(
		Set<Message> messages,
		boolean enabled,
		int performative,
		String sender,
		String receiver,
		Literal content) {
	if (enabled) {
		messages.add(new Message(
				performative, sender, receiver, content));
	}
}

private boolean randomBoolean(String message) {
	boolean value = nextBoolean();
	AJPFLogger.info(
			"eass.verification.leo.LEOVerificationEnvironment",
			message + value);
	return value;
}

private boolean nextBoolean() {
	return random_bool_generator.nextBoolean();
}