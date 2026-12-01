@Override
public Set<Message> generate_messages(String AgName, Action act) {
	TreeSet<Message> messages = new TreeSet<Message>();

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
	if (testing_movement) {
		generatePositionMessages(messages);
		generateFormationMessages(messages);
	}

	if (changing_formations) {
		addRandomMessage(
				messages, 2, "aglead", "ag1", drop_line,
				"Random ag1 drop_formation(line): ");
		addRandomMessage(
				messages, 2, "aglead", "ag1", drop_square,
				"Random ag1 drop_formation(square): ");
	}
}

private void generatePositionMessages(Set<Message> messages) {
	if (!requesting_positions) {
		return;
	}

	if (formation_line) {
		addRandomMessage(
				messages, 1, "aglead", "ag1", middle_pos,
				"Random ag1 position(middle): ");

		if (allpositions) {
			addRandomMessage(
					messages, 1, "aglead", "ag1", left_pos,
					"Random ag1 position(left): ");
			addRandomMessage(
					messages, 1, "aglead", "ag1", right_pos,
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

private void generateFormationMessages(Set<Message> messages) {
	if (!requesting_formation) {
		return;
	}

	if (formation_line) {
		addRandomMessage(
				messages, EASSAgent.PERFORM, "aglead", "ag1",
				assuming_formation_line,
				"Random ag1 assume_formation(line): ");
	}

	if (formation_square) {
		addRandomMessage(
				messages, 2, "aglead", "ag1",
				assuming_formation_square, null);
	}
}

private void generateLeaderMessages(Set<Message> messages) {
	String[] agents = { "ag1", "ag2", "ag3", "ag4" };

	Literal[] maintainingMessages = {
		ag1_maintaining, ag2_maintaining, ag3_maintaining, ag4_maintaining
	};
	Literal[] brokenMessages = {
		ag1_ab_broken, ag2_ab_broken, ag3_ab_broken, ag4_ab_broken
	};
	Literal[] positionMessages = {
		send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4
	};

	boolean[] maintaining = generateMaintainingDecisions();
	boolean[] broken = generateBrokenDecisions();
	boolean[] sendPositions = generatePositionDecisions();

	addSelectedMessages(
			messages, 1, agents, maintainingMessages, maintaining);
	addSelectedMessages(
			messages, 1, agents, brokenMessages, broken);
	addSelectedMessages(
			messages, 2, agents, positionMessages, sendPositions);
}

private boolean[] generateMaintainingDecisions() {
	boolean[] decisions = new boolean[4];

	for (int i = 0; i < decisions.length; i++) {
		decisions[i] = random_bool_generator.nextBoolean();
		logRandomDecision(
				"Random aglead maintaining(ag" + (i + 1) + "): ",
				decisions[i]);
	}

	return decisions;
}

private boolean[] generateBrokenDecisions() {
	boolean[] decisions = new boolean[4];

	if (!testing_thrusters) {
		return decisions;
	}

	decisions[0] = random_bool_generator.nextBoolean();

	if (all_can_break) {
		for (int i = 1; i < decisions.length; i++) {
			decisions[i] = random_bool_generator.nextBoolean();
		}
	}

	return decisions;
}

private boolean[] generatePositionDecisions() {
	boolean[] decisions = new boolean[4];

	if (!requesting_positions) {
		return decisions;
	}

	for (int i = 0; i < decisions.length; i++) {
		decisions[i] = random_bool_generator.nextBoolean();
		logRandomDecision(
				"Random ag1 send_position(ag" + (i + 1) + "): ",
				decisions[i]);
	}

	return decisions;
}

private void addSelectedMessages(
		Set<Message> messages,
		int performative,
		String[] senders,
		Literal[] contents,
		boolean[] selected) {

	for (int i = 0; i < selected.length; i++) {
		if (selected[i]) {
			messages.add(new Message(
					performative, senders[i], "aglead", contents[i]));
		}
	}
}

private void addRandomMessage(
		Set<Message> messages,
		int performative,
		String sender,
		String receiver,
		Literal content,
		String logMessage) {

	boolean selected = random_bool_generator.nextBoolean();

	if (logMessage != null) {
		logRandomDecision(logMessage, selected);
	}

	if (selected) {
		messages.add(new Message(performative, sender, receiver, content));
	}
}

private void logRandomDecision(String message, boolean decision) {
	AJPFLogger.info(
			"eass.verification.leo.LEOVerificationEnvironment",
			message + decision);
}