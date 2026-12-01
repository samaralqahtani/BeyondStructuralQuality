public Set<Message> generate_messages() {
	Set<Message> messages = new HashSet<Message>();

	flushPendingMessages(messages);
	processArrival(messages);
	detectAndAvoidSensor(messages);

	requesting_flight_phase = respond(
		messages,
		requesting_flight_phase,
		"Flight Phase Returned",
		createPredicate("veh", "status", vehicleStatus)
	);
	requesting_fuel = respond(
		messages,
		requesting_fuel,
		"Fuel Returned",
		createPredicate("fuel", "level", "200")
	);
	requesting_position = respond(
		messages,
		requesting_position,
		"Position Returned",
		createPredicate("position", "52", "0", "1")
	);

	processAtcRequest(messages);

	requesting_taxi_route = respondRandomly(
		messages,
		requesting_taxi_route,
		createPredicate("route", "taxi", "0", "5", "1", "90")
	);
	requesting_route = respondRandomly(
		messages,
		requesting_route,
		createPredicate("route", "cruise", "0", "200", "100", "80")
	);
	requesting_emergency_avoid = respondRandomly(
		messages,
		requesting_emergency_avoid,
		createPredicate("enacting", "emergencyAvoid")
	);

	processEnactRouteRequest(messages);

	requesting_approach = respondRandomly(
		messages,
		requesting_approach,
		createPredicate("appr", "0", "240", "100", "80")
	);

	processEnactApproachRequest(messages);
	processFlightPhaseUpdate(messages);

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

private void processArrival(Set<Message> messages) {
	boolean arrivingAtSumburgh = "cruise".equals(vehicleStatus) && !at_sumburgh;
	boolean landingAtSumburgh = "approach".equals(vehicleStatus) && !landed;

	if (!(arrivingAtSumburgh || landingAtSumburgh)) {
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

	if (arrivingAtSumburgh) {
		at_sumburgh = true;
		addEnvironmentMessage(
			messages,
			createPredicate("veh", "location", "sumburgh")
		);
		return;
	}

	landed = true;
	addEnvironmentMessage(
		messages,
		createPredicate("veh", "landed", "sumburgh")
	);
}

private boolean respond(
		Set<Message> messages,
		boolean requested,
		String logMessage,
		Predicate response
) {
	if (!requested) {
		return false;
	}

	AJPFLogger.info(logname, logMessage);
	addEnvironmentMessage(messages, response);
	return false;
}

private boolean respondRandomly(
		Set<Message> messages,
		boolean requested,
		Predicate response
) {
	if (!requested || !random_bool_generator.nextBoolean()) {
		return requested;
	}

	addEnvironmentMessage(messages, response);
	return false;
}

private void processAtcRequest(Set<Message> messages) {
	if (atc.isEmpty() || !random_bool_generator.nextBoolean()) {
		return;
	}

	AJPFLogger.info(logname, "ATC Replies");

	boolean granted = random_bool_generator.nextBoolean();
	Predicate response = new Predicate("atc");
	response.addTerm(createAtcClearance(atc, granted));

	addEnvironmentMessage(messages, response);
	atc = "";
}

private Predicate createAtcClearance(String request, boolean granted) {
	switch (request) {
		case "requestTaxiClearance":
			return createTaxiClearance(granted);
		case "requestLineUpClearance":
			return new Literal(
				granted ? "lineUpClearanceGiven" : "lineUpClearanceDenied"
			);
		default:
			return new Literal(
				granted ? "takeOffClearanceGiven" : "takeOffClearanceDenied"
			);
	}
}

private Predicate createTaxiClearance(boolean granted) {
	Predicate clearance = new Literal(
		granted ? "taxiClearanceGiven" : "taxiClearanceDenied"
	);

	if (granted) {
		clearance.addTerm(new Literal("rwy090"));
	}

	return clearance;
}

private void processEnactRouteRequest(Set<Message> messages) {
	if (isNone(requesting_enact_route)) {
		return;
	}

	Predicate response = new Predicate("enactRoute");
	response.addTerm(requesting_enact_route.getTerm(0));
	response.addTerm(requesting_enact_route.getTerm(1));

	addEnvironmentMessage(messages, response);
	requesting_enact_route = none_pred;
}

private void processEnactApproachRequest(Set<Message> messages) {
	if (isNone(requesting_enact_approach)) {
		return;
	}

	Predicate response = new Predicate("enactAppr");
	response.addTerm(
		new Literal(requesting_enact_approach.getTerm(0).toString())
	);

	addEnvironmentMessage(messages, response);
	requesting_enact_approach = none_pred;
}

private void processFlightPhaseUpdate(Set<Message> messages) {
	if (updating_flight_phase == none_pred) {
		return;
	}

	String phase = updating_flight_phase.getTerm(0).getFunctor();
	String nextStatus = statusForPhase(phase);

	if (nextStatus == null) {
		updating_flight_phase = none_pred;
		return;
	}

	if (!random_bool_generator.nextBoolean()) {
		return;
	}

	setVehicleStatus(nextStatus);
	addEnvironmentMessage(
		messages,
		createPredicate("veh", "status", vehicleStatus)
	);
	updating_flight_phase = none_pred;
}

private String statusForPhase(String phase) {
	switch (phase) {
		case "taxying":
			return at_sumburgh ? "waitingAtRamp" : "holding";
		case "lineup":
			return "linedup";
		case "takeOff":
			return "cruise";
		default:
			return null;
	}
}

private boolean isNone(Predicate predicate) {
	return predicate == none_pred || "none".equals(predicate.getFunctor());
}

private Predicate createPredicate(String functor, String... terms) {
	Predicate predicate = new Predicate(functor);
	for (String term : terms) {
		predicate.addTerm(new Literal(term));
	}
	return predicate;
}

private void addEnvironmentMessage(
		Set<Message> messages,
	Predicate content
) {
	messages.add(new Message(1, "env", "exec", content));
}