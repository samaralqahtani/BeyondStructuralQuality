public Set<Message> generate_messages() {
	Set<Message> messages = new HashSet<Message>();

	flushPendingMessages(messages);
	generateArrivalMessage(messages);
	detectAndAvoidSensor(messages);

	requesting_flight_phase = replyWithLog(
		requesting_flight_phase,
		messages,
		"Flight Phase Returned",
		createPredicate("veh", "status", vehicleStatus)
	);
	requesting_fuel = replyWithLog(
		requesting_fuel,
		messages,
		"Fuel Returned",
		createPredicate("fuel", "level", "200")
	);
	requesting_position = replyWithLog(
		requesting_position,
		messages,
		"Position Returned",
		createPredicate("position", "52", "0", "1")
	);

	generateAtcMessage(messages);

	requesting_taxi_route = replyRandomly(
		requesting_taxi_route,
		messages,
		createPredicate("route", "taxi", "0", "5", "1", "90")
	);
	requesting_route = replyRandomly(
		requesting_route,
		messages,
		createPredicate("route", "cruise", "0", "200", "100", "80")
	);
	requesting_emergency_avoid = replyRandomly(
		requesting_emergency_avoid,
		messages,
		createPredicate("enacting", "emergencyAvoid")
	);

	generateEnactRouteMessage(messages);

	requesting_approach = replyRandomly(
		requesting_approach,
		messages,
		createPredicate("appr", "0", "240", "100", "80")
	);

	generateEnactApproachMessage(messages);
	generateFlightPhaseUpdate(messages);

	AJPFLogger.info(logname, toString());
	return messages;
}

private void flushPendingMessages(Set<Message> messages) {
	for (Message message : exec_pending_messages) {
		messages.add(message);
		AJPFLogger.fine(logname, "Sent Message: " + message);
	}
	exec_pending_messages.clear();
}

private void generateArrivalMessage(Set<Message> messages) {
	if (!isArrivalPending()) {
		return;
	}

	boolean arrived = random_bool_generator.nextBoolean();
	AJPFLogger.info(
		logname,
		"At Sumburgh or Landed " + (arrived ? "True" : "False")
	);

	if (!arrived) {
		return;
	}

	completeArrival(messages);
}

private boolean isArrivalPending() {
	return ("cruise".equals(vehicleStatus) && !at_sumburgh)
		|| ("approach".equals(vehicleStatus) && !landed);
}

private void completeArrival(Set<Message> messages) {
	if ("cruise".equals(vehicleStatus)) {
		at_sumburgh = true;
		addMessage(messages, createPredicate("veh", "location", "sumburgh"));
		return;
	}

	landed = true;
	addMessage(messages, createPredicate("veh", "landed", "sumburgh"));
}

private boolean replyWithLog(
		boolean requested,
		Set<Message> messages,
		String logMessage,
		Predicate response) {
	if (requested) {
		AJPFLogger.info(logname, logMessage);
		addMessage(messages, response);
	}
	return false;
}

private boolean replyRandomly(
		boolean requested,
		Set<Message> messages,
		Predicate response) {
	if (!requested) {
		return false;
	}

	if (!random_bool_generator.nextBoolean()) {
		return true;
	}

	addMessage(messages, response);
	return false;
}

private void generateAtcMessage(Set<Message> messages) {
	if (atc == null || atc.length() == 0) {
		return;
	}

	if (!random_bool_generator.nextBoolean()) {
		return;
	}

	AJPFLogger.info(logname, "ATC Replies");
	addMessage(
		messages,
		createAtcResponse(atc, random_bool_generator.nextBoolean())
	);
	atc = "";
}

private Predicate createAtcResponse(String request, boolean granted) {
	Predicate response = new Predicate("atc");
	Predicate clearance = new Literal(
		clearanceName(request) + (granted ? "Given" : "Denied")
	);

	if (granted && "requestTaxiClearance".equals(request)) {
		clearance.addTerm(new Literal("rwy090"));
	}

	response.addTerm(clearance);
	return response;
}

private String clearanceName(String request) {
	if ("requestTaxiClearance".equals(request)) {
		return "taxiClearance";
	}
	if ("requestLineUpClearance".equals(request)) {
		return "lineUpClearance";
	}
	return "takeOffClearance";
}

private void generateEnactRouteMessage(Set<Message> messages) {
	if (isNone(requesting_enact_route)) {
		return;
	}

	Predicate response = new Predicate("enactRoute");
	response.addTerm(requesting_enact_route.getTerm(0));
	response.addTerm(requesting_enact_route.getTerm(1));

	addMessage(messages, response);
	requesting_enact_route = none_pred;
}

private void generateEnactApproachMessage(Set<Message> messages) {
	if (isNone(requesting_enact_approach)) {
		return;
	}

	Predicate response = new Predicate("enactAppr");
	response.addTerm(
		new Literal(requesting_enact_approach.getTerm(0).toString())
	);

	addMessage(messages, response);
	requesting_enact_approach = none_pred;
}

private boolean isNone(Predicate predicate) {
	return predicate == null || "none".equals(predicate.getFunctor());
}

private void generateFlightPhaseUpdate(Set<Message> messages) {
	if (isNone(updating_flight_phase)) {
		return;
	}

	String phase = updating_flight_phase.getTerm(0).getFunctor();
	int phaseIndex = findPhaseIndex(phase);

	if (phaseIndex < 0) {
		updating_flight_phase = none_pred;
		return;
	}

	if (!random_bool_generator.nextBoolean()) {
		return;
	}

	applyFlightPhase(phaseIndex);
	addMessage(
		messages,
		createPredicate("veh", "status", vehicleStatus)
	);
	updating_flight_phase = none_pred;
}

private int findPhaseIndex(String phase) {
	String[] phases = {"taxying", "lineup", "takeOff"};

	for (int index = 0; index < phases.length; index++) {
		if (phases[index].equals(phase)) {
			return index;
		}
	}

	return -1;
}

private void applyFlightPhase(int phaseIndex) {
	String[] statuses = {
		at_sumburgh ? "waitingAtRamp" : "holding",
		"linedup",
		"cruise"
	};
	setVehicleStatus(statuses[phaseIndex]);
}

private Predicate createPredicate(String functor, String... terms) {
	Predicate predicate = new Predicate(functor);

	for (String term : terms) {
		predicate.addTerm(new Literal(term));
	}

	return predicate;
}

private void addMessage(Set<Message> messages, Predicate predicate) {
	messages.add(new Message(1, "env", "exec", predicate));
}