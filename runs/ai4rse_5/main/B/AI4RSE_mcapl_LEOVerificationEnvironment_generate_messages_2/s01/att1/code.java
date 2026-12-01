public Set<Message> generate_messages(String AgName, Action act) {
	TreeSet<Message> messages = new TreeSet<Message>();

	if (agName.equals("ag1") && change_message_ag1) {
		generateAg1Messages(messages);
		change_message_ag1 = false;
	}

	if (agName.equals("aglead") && change_message_aglead) {
		generateLeaderMessages(messages);
		change_message_aglead = false;
	}

	return messages;
}

private void generateAg1Messages(Set<Message> messages) {
	Ag1MessageSelection selection = new Ag1MessageSelection();

	if (testing_movement) {
		selectAg1MovementMessages(selection);
	}

	if (changing_formations) {
		selection.dropLine = nextLoggedBoolean(
				"Random ag1 drop_formation(line): ");
		selection.dropSquare = nextLoggedBoolean(
				"Random ag1 drop_formation(square): ");
	}

	addMessageIfSelected(messages, selection.startLine, EASSAgent.PERFORM,
			"aglead", "ag1", assuming_formation_line);
	addMessageIfSelected(messages, selection.startSquare, 2,
			"aglead", "ag1", assuming_formation_square);
	addMessageIfSelected(messages, selection.middle, 1,
			"aglead", "ag1", middle_pos);
	addMessageIfSelected(messages, selection.left, 1,
			"aglead", "ag1", left_pos);
	addMessageIfSelected(messages, selection.right, 1,
			"aglead", "ag1", right_pos);
	addMessageIfSelected(messages, selection.topLeft, 1,
			"aglead", "ag1", topleft_pos);
	addMessageIfSelected(messages, selection.topRight, 1,
			"aglead", "ag1", topright_pos);
	addMessageIfSelected(messages, selection.bottomLeft, 1,
			"aglead", "ag1", bottomleft_pos);
	addMessageIfSelected(messages, selection.bottomRight, 1,
			"aglead", "ag1", bottomright_pos);
	addMessageIfSelected(messages, selection.dropLine, 2,
			"aglead", "ag1", drop_line);
	addMessageIfSelected(messages, selection.dropSquare, 2,
			"aglead", "ag1", drop_square);
}

private void selectAg1MovementMessages(Ag1MessageSelection selection) {
	if (requesting_positions) {
		selectAg1PositionMessages(selection);
	}

	if (requesting_formation) {
		selectAg1FormationMessages(selection);
	}
}

private void selectAg1PositionMessages(Ag1MessageSelection selection) {
	if (formation_line) {
		selection.middle = nextLoggedBoolean(
				"Random ag1 position(middle): ");

		if (allpositions) {
			selection.left = nextLoggedBoolean(
					"Random ag1 position(left): ");
			selection.right = nextLoggedBoolean(
					"Random ag1 position(right): ");
		}
	}

	if (formation_square) {
		selection.topLeft = random_bool_generator.nextBoolean();

		if (allpositions) {
			selection.topRight = random_bool_generator.nextBoolean();
			selection.bottomLeft = random_bool_generator.nextBoolean();
			selection.bottomRight = random_bool_generator.nextBoolean();
		}
	}
}

private void selectAg1FormationMessages(Ag1MessageSelection selection) {
	if (formation_line) {
		selection.startLine = nextLoggedBoolean(
				"Random ag1 assume_formation(line): ");
	}

	if (formation_square) {
		selection.startSquare = random_bool_generator.nextBoolean();
	}
}

private void generateLeaderMessages(Set<Message> messages) {
	LeaderMessageSelection selection = selectLeaderMessages();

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

	addSelectedMessages(messages, selection.maintaining, 1,
			agents, maintainingMessages);
	addSelectedMessages(messages, selection.broken, 1,
			agents, brokenMessages);
	addSelectedMessages(messages, selection.sendPosition, 2,
			agents, positionMessages);
}

private LeaderMessageSelection selectLeaderMessages() {
	LeaderMessageSelection selection = new LeaderMessageSelection();

	selection.maintaining[0] = nextLoggedBoolean(
			"Random aglead maintaining(ag1): ");
	selection.maintaining[1] = nextLoggedBoolean(
			"Random aglead maintaining(ag2): ");
	selection.maintaining[2] = nextLoggedBoolean(
			"Random aglead maintaining(ag3): ");
	selection.maintaining[3] = nextLoggedBoolean(
			"Random aglead maintaining(ag4): ");

	if (testing_thrusters) {
		selection.broken[0] = random_bool_generator.nextBoolean();

		if (all_can_break) {
			selection.broken[1] = random_bool_generator.nextBoolean();
			selection.broken[2] = random_bool_generator.nextBoolean();
			selection.broken[3] = random_bool_generator.nextBoolean();
		}
	}

	if (requesting_positions) {
		selection.sendPosition[0] = nextLoggedBoolean(
				"Random ag1 send_position(ag1): ");
		selection.sendPosition[1] = nextLoggedBoolean(
				"Random ag1 send_position(ag2): ");
		selection.sendPosition[2] = nextLoggedBoolean(
				"Random ag1 send_position(ag3): ");
		selection.sendPosition[3] = nextLoggedBoolean(
				"Random ag1 send_position(ag4): ");
	}

	return selection;
}

private void addSelectedMessages(Set<Message> messages,
		boolean[] selections, int performative, String[] senders,
		Literal[] contents) {
	for (int i = 0; i < selections.length; i++) {
		addMessageIfSelected(messages, selections[i], performative,
				senders[i], "aglead", contents[i]);
	}
}

private void addMessageIfSelected(Set<Message> messages, boolean selected,
		int performative, String sender, String receiver, Literal content) {
	if (selected) {
		messages.add(new Message(performative, sender, receiver, content));
	}
}

private boolean nextLoggedBoolean(String description) {
	boolean value = random_bool_generator.nextBoolean();
	AJPFLogger.info(
			"eass.verification.leo.LEOVerificationEnvironment",
			description + value);
	return value;
}

private static final class Ag1MessageSelection {
	private boolean startLine;
	private boolean startSquare;
	private boolean middle;
	private boolean left;
	private boolean right;
	private boolean topLeft;
	private boolean topRight;
	private boolean bottomLeft;
	private boolean bottomRight;
	private boolean dropLine;
	private boolean dropSquare;
}

private static final class LeaderMessageSelection {
	private final boolean[] maintaining = new boolean[4];
	private final boolean[] broken = new boolean[4];
	private final boolean[] sendPosition = new boolean[4];
}