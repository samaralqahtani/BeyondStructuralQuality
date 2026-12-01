public Set<Message> generate_messages(String AgName, Action act) {
	Set<Message> messages = new TreeSet<Message>();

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
	if (testing_movement) {
		generateAg1PositionMessages(messages);
		generateAg1FormationMessages(messages);
	}

	if (changing_formations) {
		addRandomMessage(
				messages,
				2,
				"aglead",
				"ag1",
				drop_line,
				"Random ag1 drop_formation(line): ");

		addRandomMessage(
				messages,
				2,
				"aglead",
				"ag1",
				drop_square,
				"Random ag1 drop_formation(square): ");
	}
}

private void generateAg1PositionMessages(Set<Message> messages) {
	if (!requesting_positions) {
		return;
	}

	if (formation_line) {
		addRandomMessage(
				messages,
				1,
				"aglead",
				"ag1",
				middle_pos,
				"Random ag1 position(middle): ");

		if (allpositions) {
			addRandomMessage(
					messages,
					1,
					"aglead",
					"ag1",
					left_pos,
					"Random ag1 position(left): ");

			addRandomMessage(
					messages,
					1,
					"aglead",
					"ag1",
					right_pos,
					"Random ag1 position(right): ");
		}
	}

	if (formation_square) {
		addRandomMessage(messages, 1, "aglead", "ag1", topleft_pos, null);

		if (allpositions) {
			addRandomMessage(messages, 1, "aglead", "ag1", topright_pos, null);
			addRandomMessage(messages, 1, "aglead", "ag1", bottomleft_pos, null);
			addRandomMessage(messages, 1, "aglead", "ag1", bottomright_pos, null);
		}
	}
}

private void generateAg1FormationMessages(Set<Message> messages) {
	if (!requesting_formation) {
		return;
	}

	if (formation_line) {
		addRandomMessage(
				messages,
				EASSAgent.PERFORM,
				"aglead",
				"ag1",
				assuming_formation_line,
				"Random ag1 assume_formation(line): ");
	}

	if (formation_square) {
		addRandomMessage(
				messages,
				2,
				"aglead",
				"ag1",
				assuming_formation_square,
				null);
	}
}

private void generateLeaderMessages(Set<Message> messages) {
	generateMaintainingMessages(messages);
	generateBrokenThrusterMessages(messages);
	generatePositionRequestMessages(messages);
}

private void generateMaintainingMessages(Set<Message> messages) {
	addRandomMessage(
			messages,
			1,
			"ag1",
			"aglead",
			ag1_maintaining,
			"Random aglead maintaining(ag1): ");

	addRandomMessage(
			messages,
			1,
			"ag2",
			"aglead",
			ag2_maintaining,
			"Random aglead maintaining(ag2): ");

	addRandomMessage(
			messages,
			1,
			"ag3",
			"aglead",
			ag3_maintaining,
			"Random aglead maintaining(ag3): ");

	addRandomMessage(
			messages,
			1,
			"ag4",
			"aglead",
			ag4_maintaining,
			"Random aglead maintaining(ag4): ");
}

private void generateBrokenThrusterMessages(Set<Message> messages) {
	if (!testing_thrusters) {
		return;
	}

	addRandomMessage(messages, 1, "ag1", "aglead", ag1_ab_broken, null);

	if (all_can_break) {
		addRandomMessage(messages, 1, "ag2", "aglead", ag2_ab_broken, null);
		addRandomMessage(messages, 1, "ag3", "aglead", ag3_ab_broken, null);
		addRandomMessage(messages, 1, "ag4", "aglead", ag4_ab_broken, null);
	}
}

private void generatePositionRequestMessages(Set<Message> messages) {
	if (!requesting_positions) {
		return;
	}

	addRandomMessage(
			messages,
			2,
			"ag1",
			"aglead",
			send_pos_ag1,
			"Random ag1 send_position(ag1): ");

	addRandomMessage(
			messages,
			2,
			"ag2",
			"aglead",
			send_pos_ag2,
			"Random ag1 send_position(ag2): ");

	addRandomMessage(
			messages,
			2,
			"ag3",
			"aglead",
			send_pos_ag3,
			"Random ag1 send_position(ag3): ");

	addRandomMessage(
			messages,
			2,
			"ag4",
			"aglead",
			send_pos_ag4,
			"Random ag1 send_position(ag4): ");
}

private void addRandomMessage(
		Set<Message> messages,
		int performative,
		String sender,
		String receiver,
		Predicate content,
		String logPrefix) {

	boolean send = random_bool_generator.nextBoolean();

	if (logPrefix != null) {
		AJPFLogger.info(
				"eass.verification.leo.LEOVerificationEnvironment",
				logPrefix + send);
	}

	if (send) {
		messages.add(new Message(performative, sender, receiver, content));
	}
}