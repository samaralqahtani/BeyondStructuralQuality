public Set<Message> generate_messages(String AgName, Action act) {
	TreeSet<Message> messages = new TreeSet<Message>();

	if ("ag1".equals(agName) && change_message_ag1) {
		generateAg1Messages(messages);
		change_message_ag1 = false;
	} else if ("aglead".equals(agName) && change_message_aglead) {
		generateAgLeadMessages(messages);
		change_message_aglead = false;
	}

	return messages;
}

private void generateAg1Messages(Set<Message> messages) {
	boolean sendMiddle = false;
	boolean sendLeft = false;
	boolean sendRight = false;
	boolean sendTopLeft = false;
	boolean sendTopRight = false;
	boolean sendBottomLeft = false;
	boolean sendBottomRight = false;
	boolean sendStartLine = false;
	boolean sendStartSquare = false;

	if (testing_movement && requesting_positions) {
		if (formation_line) {
			sendMiddle = randomBoolean("Random ag1 position(middle): ");
			if (allpositions) {
				sendLeft = randomBoolean("Random ag1 position(left): ");
				sendRight = randomBoolean("Random ag1 position(right): ");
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

	if (testing_movement && requesting_formation) {
		if (formation_line) {
			sendStartLine =
					randomBoolean("Random ag1 assume_formation(line): ");
		}
		if (formation_square) {
			sendStartSquare = random_bool_generator.nextBoolean();
		}
	}

	boolean dropLine = false;
	boolean dropSquare = false;
	if (changing_formations) {
		dropLine = randomBoolean("Random ag1 drop_formation(line): ");
		dropSquare = randomBoolean("Random ag1 drop_formation(square): ");
	}

	addIf(messages, sendStartLine,
			new Message(EASSAgent.PERFORM, "aglead", "ag1",
					assuming_formation_line));
	addIf(messages, sendStartSquare,
			new Message(2, "aglead", "ag1", assuming_formation_square));

	addIf(messages, sendMiddle,
			new Message(1, "aglead", "ag1", middle_pos));
	addIf(messages, sendLeft,
			new Message(1, "aglead", "ag1", left_pos));
	addIf(messages, sendRight,
			new Message(1, "aglead", "ag1", right_pos));
	addIf(messages, sendTopLeft,
			new Message(1, "aglead", "ag1", topleft_pos));
	addIf(messages, sendTopRight,
			new Message(1, "aglead", "ag1", topright_pos));
	addIf(messages, sendBottomLeft,
			new Message(1, "aglead", "ag1", bottomleft_pos));
	addIf(messages, sendBottomRight,
			new Message(1, "aglead", "ag1", bottomright_pos));

	addIf(messages, dropLine,
			new Message(2, "aglead", "ag1", drop_line));
	addIf(messages, dropSquare,
			new Message(2, "aglead", "ag1", drop_square));
}

private void generateAgLeadMessages(Set<Message> messages) {
	boolean ag1Maintain =
			randomBoolean("Random aglead maintaining(ag1): ");
	boolean ag2Maintain =
			randomBoolean("Random aglead maintaining(ag2): ");
	boolean ag3Maintain =
			randomBoolean("Random aglead maintaining(ag3): ");
	boolean ag4Maintain =
			randomBoolean("Random aglead maintaining(ag4): ");

	boolean ag1Broken = false;
	boolean ag2Broken = false;
	boolean ag3Broken = false;
	boolean ag4Broken = false;

	if (testing_thrusters) {
		ag1Broken = random_bool_generator.nextBoolean();
		if (all_can_break) {
			ag2Broken = random_bool_generator.nextBoolean();
			ag3Broken = random_bool_generator.nextBoolean();
			ag4Broken = random_bool_generator.nextBoolean();
		}
	}

	boolean ag1SendPosition = false;
	boolean ag2SendPosition = false;
	boolean ag3SendPosition = false;
	boolean ag4SendPosition = false;

	if (requesting_positions) {
		ag1SendPosition =
				randomBoolean("Random ag1 send_position(ag1): ");
		ag2SendPosition =
				randomBoolean("Random ag1 send_position(ag2): ");
		ag3SendPosition =
				randomBoolean("Random ag1 send_position(ag3): ");
		ag4SendPosition =
				randomBoolean("Random ag1 send_position(ag4): ");
	}

	addIf(messages, ag1Maintain,
			new Message(1, "ag1", "aglead", ag1_maintaining));
	addIf(messages, ag2Maintain,
			new Message(1, "ag2", "aglead", ag2_maintaining));
	addIf(messages, ag3Maintain,
			new Message(1, "ag3", "aglead", ag3_maintaining));
	addIf(messages, ag4Maintain,
			new Message(1, "ag4", "aglead", ag4_maintaining));

	addIf(messages, ag1Broken,
			new Message(1, "ag1", "aglead", ag1_ab_broken));
	addIf(messages, ag2Broken,
			new Message(1, "ag2", "aglead", ag2_ab_broken));
	addIf(messages, ag3Broken,
			new Message(1, "ag3", "aglead", ag3_ab_broken));
	addIf(messages, ag4Broken,
			new Message(1, "ag4", "aglead", ag4_ab_broken));

	addIf(messages, ag1SendPosition,
			new Message(2, "ag1", "aglead", send_pos_ag1));
	addIf(messages, ag2SendPosition,
			new Message(2, "ag2", "aglead", send_pos_ag2));
	addIf(messages, ag3SendPosition,
			new Message(2, "ag3", "aglead", send_pos_ag3));
	addIf(messages, ag4SendPosition,
			new Message(2, "ag4", "aglead", send_pos_ag4));
}

private boolean randomBoolean(String logMessage) {
	boolean value = random_bool_generator.nextBoolean();
	AJPFLogger.info(
			"eass.verification.leo.LEOVerificationEnvironment",
			logMessage + value);
	return value;
}

private void addIf(Set<Message> messages, boolean condition, Message message) {
	if (condition) {
		messages.add(message);
	}
}