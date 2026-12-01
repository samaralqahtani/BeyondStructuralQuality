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
	boolean[] positions = generateAg1PositionFlags();
	boolean[] formations = generateAg1FormationFlags();
	boolean[] drops = generateFormationDropFlags();

	addMessages(
			messages,
			positions,
			1,
			"aglead",
			"ag1",
			new Literal[] {
				middle_pos,
				left_pos,
				right_pos,
				topleft_pos,
				topright_pos,
				bottomleft_pos,
				bottomright_pos
			});

	addMessageIf(
			messages,
			formations[0],
			EASSAgent.PERFORM,
			"aglead",
			"ag1",
			assuming_formation_line);
	addMessageIf(
			messages,
			formations[1],
			2,
			"aglead",
			"ag1",
			assuming_formation_square);

	addMessages(
			messages,
			drops,
			2,
			"aglead",
			"ag1",
			new Literal[] { drop_line, drop_square });
}

private boolean[] generateAg1PositionFlags() {
	boolean[] positions = new boolean[7];

	if (!testing_movement || !requesting_positions) {
		return positions;
	}

	if (formation_line) {
		positions[0] = randomBoolean(
				"Random ag1 position(middle): ");
		if (allpositions) {
			positions[1] = randomBoolean(
					"Random ag1 position(left): ");
			positions[2] = randomBoolean(
					"Random ag1 position(right): ");
		}
	}

	if (formation_square) {
		positions[3] = random_bool_generator.nextBoolean();
		if (allpositions) {
			positions[4] = random_bool_generator.nextBoolean();
			positions[5] = random_bool_generator.nextBoolean();
			positions[6] = random_bool_generator.nextBoolean();
		}
	}

	return positions;
}

private boolean[] generateAg1FormationFlags() {
	boolean[] formations = new boolean[2];

	if (!testing_movement || !requesting_formation) {
		return formations;
	}

	if (formation_line) {
		formations[0] = randomBoolean(
				"Random ag1 assume_formation(line): ");
	}
	if (formation_square) {
		formations[1] = random_bool_generator.nextBoolean();
	}

	return formations;
}

private boolean[] generateFormationDropFlags() {
	boolean[] drops = new boolean[2];

	if (changing_formations) {
		drops[0] = randomBoolean(
				"Random ag1 drop_formation(line): ");
		drops[1] = randomBoolean(
				"Random ag1 drop_formation(square): ");
	}

	return drops;
}

private void generateLeaderMessages(Set<Message> messages) {
	boolean[] maintaining = generateMaintainingFlags();
	boolean[] broken = generateBrokenFlags();
	boolean[] sendPositions = generateSendPositionFlags();

	addLeaderMessages(
			messages,
			maintaining,
			1,
			new Literal[] {
				ag1_maintaining,
				ag2_maintaining,
				ag3_maintaining,
				ag4_maintaining
			});

	addLeaderMessages(
			messages,
			broken,
			1,
			new Literal[] {
				ag1_ab_broken,
				ag2_ab_broken,
				ag3_ab_broken,
				ag4_ab_broken
			});

	addLeaderMessages(
			messages,
			sendPositions,
			2,
			new Literal[] {
				send_pos_ag1,
				send_pos_ag2,
				send_pos_ag3,
				send_pos_ag4
			});
}

private boolean[] generateMaintainingFlags() {
	boolean[] maintaining = new boolean[4];

	for (int i = 0; i < maintaining.length; i++) {
		maintaining[i] = randomBoolean(
				"Random aglead maintaining(ag" + (i + 1) + "): ");
	}

	return maintaining;
}

private boolean[] generateBrokenFlags() {
	boolean[] broken = new boolean[4];

	if (!testing_thrusters) {
		return broken;
	}

	broken[0] = random_bool_generator.nextBoolean();
	if (all_can_break) {
		for (int i = 1; i < broken.length; i++) {
			broken[i] = random_bool_generator.nextBoolean();
		}
	}

	return broken;
}

private boolean[] generateSendPositionFlags() {
	boolean[] sendPositions = new boolean[4];

	if (!requesting_positions) {
		return sendPositions;
	}

	for (int i = 0; i < sendPositions.length; i++) {
		sendPositions[i] = randomBoolean(
				"Random ag1 send_position(ag" + (i + 1) + "): ");
	}

	return sendPositions;
}

private boolean randomBoolean(String logMessage) {
	boolean value = random_bool_generator.nextBoolean();
	AJPFLogger.info(
			"eass.verification.leo.LEOVerificationEnvironment",
			logMessage + value);
	return value;
}

private void addMessages(
		Set<Message> messages,
		boolean[] selected,
		int performative,
		String sender,
		String receiver,
		Literal[] contents) {
	for (int i = 0; i < selected.length; i++) {
		addMessageIf(
				messages,
				selected[i],
				performative,
				sender,
				receiver,
				contents[i]);
	}
}

private void addLeaderMessages(
		Set<Message> messages,
		boolean[] selected,
		int performative,
		Literal[] contents) {
	for (int i = 0; i < selected.length; i++) {
		addMessageIf(
				messages,
				selected[i],
				performative,
				"ag" + (i + 1),
				"aglead",
				contents[i]);
	}
}

private void addMessageIf(
		Set<Message> messages,
		boolean selected,
		int performative,
		String sender,
		String receiver,
		Literal content) {
	if (selected) {
		messages.add(new Message(
				performative,
				sender,
				receiver,
				content));
	}
}