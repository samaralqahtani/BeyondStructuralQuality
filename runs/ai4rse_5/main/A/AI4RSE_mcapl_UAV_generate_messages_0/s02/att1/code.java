public Set<Message> generate_messages() {
	Set<Message> messages = new HashSet<Message>();

	sendPendingMessages(messages);
	handleArrivalEvent(messages);
	detectAndAvoidSensor(messages);

	handleFlightPhaseRequest(messages);
	handleFuelRequest(messages);
	handlePositionRequest(messages);
	handleAtcRequest(messages);
	handleTaxiRouteRequest(messages);
	handleRouteRequest(messages);
	handleEmergencyAvoidRequest(messages);
	handleEnactRouteRequest(messages);
	handleApproachRequest(messages);
	handleEnactApproachRequest(messages);
	handleFlightPhaseUpdate(messages);

	AJPFLogger.info(logname, toString());
	return messages;
}

private void sendPendingMessages(Set<Message> messages) {
	for (Message message : exec_pending_messages) {
		messages.add(message);
		AJPFLogger.fine(logname, "Sent Message: " + message);
	}
	exec_pending_messages.clear();
}

private void handleArrivalEvent(Set<Message> messages) {
	if (!isAwaitingArrivalEvent()) {
		return;
	}

	boolean eventOccurred = random_bool_generator.nextBoolean();
	AJPFLogger.info(
			logname,
			eventOccurred
				? "At Sumburgh or Landed True"
				: "At Sumburgh or Landed False"
	);

	if (!eventOccurred) {
		return;
	}

	if ("cruise".equals(vehicleStatus) && !at_sumburgh) {
		at_sumburgh = true;
		addMessage(messages, predicate("veh", "location", "sumburgh"));
	} else if ("approach".equals(vehicleStatus) && !landed) {
		landed = true;
		addMessage(messages, predicate("veh", "landed", "sumburgh"));
	}
}

private boolean isAwaitingArrivalEvent() {
	return ("cruise".equals(vehicleStatus) && !at_sumburgh)
		|| ("approach".equals(vehicleStatus) && !landed);
}

private void handleFlightPhaseRequest(Set<Message> messages) {
	if (!requesting_flight_phase) {
		return;
	}

	AJPFLogger.info(logname, "Flight Phase Returned");
	addMessage(messages, predicate("veh", "status", vehicleStatus));
	requesting_flight_phase = false;
}

private void handleFuelRequest(Set<Message> messages) {
	if (!requesting_fuel) {
		return;
	}

	AJPFLogger.info(logname, "Fuel Returned");
	addMessage(messages, predicate("fuel", "level", "200"));
	requesting_fuel = false;
}

private void handlePositionRequest(Set<Message> messages) {
	if (!requesting_position) {
		return;
	}

	AJPFLogger.info(logname, "Position Returned");
	addMessage(messages, predicate("position", "52", "0", "1"));
	requesting_position = false;
}

private void handleAtcRequest(Set<Message> messages) {
	if (atc == null || atc.isEmpty() || !random_bool_generator.nextBoolean()) {
		return;
	}

	AJPFLogger.info(logname, "ATC Replies");

	boolean clearanceGranted = random_bool_generator.nextBoolean();
	Predicate response = new Predicate("atc");
	response.addTerm(createAtcResponse(atc, clearanceGranted));

	addMessage(messages, response);
	atc = "";
}

private Predicate createAtcResponse(String request, boolean granted) {
	if ("requestTaxiClearance".equals(request)) {
		return granted
			? taxiClearanceGranted()
			: new Literal("taxiClearanceDenied");
	}

	if ("requestLineUpClearance".equals(request)) {
		return new Literal(
			granted ? "lineUpClearanceGiven" : "lineUpClearanceDenied"
		);
	}

	return new Literal(
		granted ? "takeOffClearanceGiven" : "takeOffClearanceDenied"
	);
}

private Predicate taxiClearanceGranted() {
	Predicate clearance = new Literal("taxiClearanceGiven");
	clearance.addTerm(new Literal("rwy090"));
	return clearance;
}

private void handleTaxiRouteRequest(Set<Message> messages) {
	if (!requesting_taxi_route || !random_bool_generator.nextBoolean()) {
		return;
	}

	addMessage(
		messages,
		predicate("route", "taxi", "0", "5", "1", "90")
	);
	requesting_taxi_route = false;
}

private void handleRouteRequest(Set<Message> messages) {
	if (!requesting_route || !random_bool_generator.nextBoolean()) {
		return;
	}

	addMessage(
		messages,
		predicate("route", "cruise", "0", "200", "100", "80")
	);
	requesting_route = false;
}

private void handleEmergencyAvoidRequest(Set<Message> messages) {
	if (!requesting_emergency_avoid || !random_bool_generator.nextBoolean()) {
		return;
	}

	addMessage(messages, predicate("enacting", "emergencyAvoid"));
	requesting_emergency_avoid = false;
}

private void handleEnactRouteRequest(Set<Message> messages) {
	if (requesting_enact_route == null
			|| "none".equals(requesting_enact_route.getFunctor())) {
		return;
	}

	Predicate response = new Predicate("enactRoute");
	response.addTerm(requesting_enact_route.getTerm(0));
	response.addTerm(requesting_enact_route.getTerm(1));

	addMessage(messages, response);
	requesting_enact_route = none_pred;
}

private void handleApproachRequest(Set<Message> messages) {
	if (!requesting_approach || !random_bool_generator.nextBoolean()) {
		return;
	}

	addMessage(
		messages,
		predicate("appr", "0", "240", "100", "80")
	);
	requesting_approach = false;
}

private void handleEnactApproachRequest(Set<Message> messages) {
	if (requesting_enact_approach == null
			|| "none".equals(requesting_enact_approach.getFunctor())) {
		return;
	}

	Predicate response = new Predicate("enactAppr");
	response.addTerm(
		new Literal(requesting_enact_approach.getTerm(0).toString())
	);

	addMessage(messages, response);
	requesting_enact_approach = none_pred;
}

private void handleFlightPhaseUpdate(Set<Message> messages) {
	if (updating_flight_phase == none_pred) {
		return;
	}

	String requestedPhase = updating_flight_phase.getTerm(0).getFunctor();
	if (!isSupportedFlightPhase(requestedPhase)) {
		updating_flight_phase = none_pred;
		return;
	}

	if (!random_bool_generator.nextBoolean()) {
		return;
	}

	updateVehicleStatus(requestedPhase);
	addMessage(messages, predicate("veh", "status", vehicleStatus));
	updating_flight_phase = none_pred;
}

private boolean isSupportedFlightPhase(String phase) {
	return "taxying".equals(phase)
		|| "lineup".equals(phase)
		|| "takeOff".equals(phase);
}

private void updateVehicleStatus(String phase) {
	if ("taxying".equals(phase)) {
		setVehicleStatus(at_sumburgh ? "waitingAtRamp" : "holding");
	} else if ("lineup".equals(phase)) {
		setVehicleStatus("linedup");
	} else if ("takeOff".equals(phase)) {
		setVehicleStatus("cruise");
	}
}

private Predicate predicate(String functor, String... terms) {
	Predicate predicate = new Predicate(functor);
	for (String term : terms) {
		predicate.addTerm(new Literal(term));
	}
	return predicate;
}

private void addMessage(Set<Message> messages, Predicate predicate) {
	messages.add(new Message(1, "env", "exec", predicate));
}