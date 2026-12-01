public Set<Message> generate_messages(String AgName, Action act) {
		TreeSet<Message> messages = new TreeSet<Message>();
		
		if (agName.equals("ag1")) {
			messages.addAll(generateAg1Messages());
		} else if (agName.equals("aglead")) {
			messages.addAll(generateAgLeadMessages());
		}
		
		return messages;
	}

	private Set<Message> generateAg1Messages() {
		TreeSet<Message> messages = new TreeSet<Message>();
		
		if (!change_message_ag1) {
			return messages;
		}
		
		boolean send_start_line = false;
		boolean send_start_square = false;
		boolean send_middle = false;
		boolean send_left = false;
		boolean send_right = false;
		boolean send_topleft = false;
		boolean send_topright = false;
		boolean send_bottomleft = false;
		boolean send_bottomright = false;
		boolean send_none = false;
		boolean dropline = false;
		boolean dropsquare = false;

		if (testing_movement) {
			if (requesting_positions) {
				send_middle = getRandomAndLog("Random ag1 position(middle): ");
				if (formation_line && allpositions) {
					send_left = getRandomAndLog("Random ag1 position(left): ");
					send_right = getRandomAndLog("Random ag1 position(right): ");
				}
				if (formation_square && allpositions) {
					send_topleft = getRandomAndLog("");
					send_topright = getRandomAndLog("");
					send_bottomleft = getRandomAndLog("");
					send_bottomright = getRandomAndLog("");
				}
			}
			if (requesting_formation) {
				if (formation_line) {
					send_start_line = getRandomAndLog("Random ag1 assume_formation(line): ");
				}
				if (formation_square) {
					send_start_square = getRandomAndLog("");
				}
			}
		}
						
		if (changing_formations) {
			dropline = getRandomAndLog("Random ag1 drop_formation(line): ");
			dropsquare = getRandomAndLog("Random ag1 drop_formation(square): ");
		}
								
		addMessageIfTrue(messages, send_start_line, assuming_formation_line, "aglead", "ag1");
		addMessageIfTrue(messages, send_start_square, assuming_formation_square, "aglead", "ag1");
		addMessageIfTrue(messages, send_middle, middle_pos, "aglead", "ag1");
		addMessageIfTrue(messages, send_left, left_pos, "aglead", "ag1");
		addMessageIfTrue(messages, send_right, right_pos, "aglead", "ag1");
		addMessageIfTrue(messages, send_topleft, topleft_pos, "aglead", "ag1");
		addMessageIfTrue(messages, send_topright, topright_pos, "aglead", "ag1");
		addMessageIfTrue(messages, send_bottomleft, bottomleft_pos, "aglead", "ag1");
		addMessageIfTrue(messages, send_bottomright, bottomright_pos, "aglead", "ag1");
		addMessageIfTrue(messages, send_none, none_pos, "aglead", "ag1");
		addMessageIfTrue(messages, dropline, drop_line, "aglead", "ag1", 2);
		addMessageIfTrue(messages, dropsquare, drop_square, "aglead", "ag1", 2);
		
		change_message_ag1 = false;
		return messages;
	}

	private Set<Message> generateAgLeadMessages() {
		TreeSet<Message> messages = new TreeSet<Message>();
		
		if (!change_message_aglead) {
			return messages;
		}
		
		boolean ag1maintain = getRandomAndLog("Random aglead maintaining(ag1): ");
		boolean ag2maintain = getRandomAndLog("Random aglead maintaining(ag2): ");
		boolean ag3maintain = getRandomAndLog("Random aglead maintaining(ag3): ");
		boolean ag4maintain = getRandomAndLog("Random aglead maintaining(ag4): ");
		
		boolean ag1broken = false;
		boolean ag2broken = false;
		boolean ag3broken = false;
		boolean ag4broken = false;
		
		if (testing_thrusters) {
			ag1broken = getRandomAndLog("");
			if (all_can_break) {
				ag2broken = getRandomAndLog("");
				ag3broken = getRandomAndLog("");
				ag4broken = getRandomAndLog("");
			}
		}
		
		boolean[] sendPositions = new boolean[4];
		if (requesting_positions) {
			for (int i = 0; i < 4; i++) {
				sendPositions[i] = getRandomAndLog("Random ag1 send_position(ag" + (i+1) + "): ");
			}
		}
		
		addMessageIfTrue(messages, ag1maintain, ag1_maintaining, "ag1", "aglead");
		addMessageIfTrue(messages, ag2maintain, ag2_maintaining, "ag2", "aglead");
		addMessageIfTrue(messages, ag3maintain, ag3_maintaining, "ag3", "aglead");
		addMessageIfTrue(messages, ag4maintain, ag4_maintaining, "ag4", "aglead");
		
		addMessageIfTrue(messages, ag1broken, ag1_ab_broken, "ag1", "aglead");
		addMessageIfTrue(messages, ag2broken, ag2_ab_broken, "ag2", "aglead");
		addMessageIfTrue(messages, ag3broken, ag3_ab_broken, "ag3", "aglead");
		addMessageIfTrue(messages, ag4broken, ag4_ab_broken, "ag4", "aglead");
		
		Literal[] sendPosLiterals = {send_pos_ag1, send_pos_ag2, send_pos_ag3, send_pos_ag4};
		for (int i = 0; i < 4; i++) {
			if (sendPositions[i]) {
				Message msg = new Message(2, "ag" + (i+1), "aglead", sendPosLiterals[i]);
				messages.add(msg);
			}
		}
				
		change_message_aglead = false;
		return messages;
	}

	private boolean getRandomAndLog(String logMessage) {
		boolean result = random_bool_generator.nextBoolean();
		if (!logMessage.isEmpty()) {
			AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", logMessage + result);
		}
		return result;
	}

	private void addMessageIfTrue(TreeSet<Message> messages, boolean condition, Literal content, String receiver, String sender) {
		addMessageIfTrue(messages, condition, content, receiver, sender, 1);
	}

	private void addMessageIfTrue(TreeSet<Message> messages, boolean condition, Literal content, String receiver, String sender, int ilf) {
		if (condition) {
			Message msg = new Message(ilf, receiver, sender, content);
			messages.add(msg);
		}
	}