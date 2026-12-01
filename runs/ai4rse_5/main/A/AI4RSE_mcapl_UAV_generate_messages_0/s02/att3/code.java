public Set<Message> generate_messages() {
	Set<Message> messages = new HashSet<Message>();

	flushPendingMessages(messages);
	processArrival(messages);
	detectAndAvoidSensor(messages);

	requesting_flight_phase = processImmediateRequest(
			requesting_flight_phase,
			messages,
			"Flight Phase Returned",
			"veh",
			"status",
			vehicleStatus);

	requesting_fuel = processImmediateRequest(
			requesting_fuel,
			messages,
			"Fuel Returned",
			"fuel",
			"level",
			"200");

	requesting_position = processImmediateRequest(
			requesting_position,
			messages,
			"Position Returned",
			"position",
			"52",
			"0",
			"1");

	processAtcRequest(messages);

	requesting_taxi_route = processRandomRequest(
			requesting_taxi_route,
			messages,
			"route",
			"taxi",
			"0",
			"5",
			"1",
			"90");

	requesting_route = processRandomRequest(
			requesting_route,
			messages,
			"route",
			"cruise",
			"0",
			"200",
			"100",
			"80");

	requesting_emergency_avoid = processRandomRequest(
			requesting_emergency_avoid,
			messages,
			"enacting",
			"emergencyAvoid");

	processEnactRouteRequest(messages);

	requesting_approach = processRandomRequest(
			requesting_approach,
			messages,
			"appr",
			"0",
			"240",
			"100",
			"80");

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
	if (!isArrivalPending()) {
		return;
	}

	boolean completed = random_bool_generator.nextBoolean();
	AJPFLogger.info(
			logname,
			"At Sumburgh or Landed " + (completed ? "True" : "False"));

	if (completed) {
		completeArrival(messages);
	}
}

private boolean isArrivalPending() {
	return isVehicleStatus("cruise") && !at_sumburgh
			|| isVehicleStatus("approach") && !landed;
}

private void completeArrival(Set<Message> messages) {
	if (isVehicleStatus("cruise")) {
		at_sumburgh = true;
		addMessage(messages, predicate("veh", "location", "sumburgh"));
		return;
	}

	landed = true;
	addMessage(messages, predicate("veh", "landed", "sumburgh"));
}

private boolean isVehicleStatus(String status) {
	return status.equals(vehicleStatus);
}

private boolean processImmediateRequest(
		boolean requested,
		Set<Message> messages,
		String logMessage,
		String functor,
		String... terms) {

	if (!requested) {
		return false;
	}

	AJPFLogger.info(logname, logMessage);
	addMessage(messages, predicate(functor, terms));
	return false;
}

private boolean processRandomRequest(
		boolean requested,
		Set<Message> messages,
		String functor,
		String... terms) {

	if (!requested || !random_bool_generator.nextBoolean()) {
		return requested;
	}

	addMessage(messages, predicate(functor, terms));
	return false;
}

private void processAtcRequest(Set<Message> messages) {
	if (isEmpty(atc) || !random_bool_generator.nextBoolean()) {
		return;
	}

	AJPFLogger.info(logname, "ATC Replies");

	boolean granted = random_bool_generator.nextBoolean();
	addMessage(messages, createAtcResponse(atc, granted));
	atc = "";
}

private Predicate createAtcResponse(String request, boolean granted) {
	Predicate response = new Predicate("atc");
	Predicate clearance = createClearance(request, granted);

	response.addTerm(clearance);
	return response;
}

private Predicate createClearance(String request, boolean granted) {
	Predicate clearance = new Literal(
			clearanceType(request) + (granted ? "Given" : "Denied"));

	if (granted && "requestTaxiClearance".equals(request)) {
		clearance.addTerm(new Literal("rwy090"));
	}

	return clearance;
}

private String clearanceType(String request) {
	if ("requestTaxiClearance".equals(request)) {
		return "taxiClearance";
	}

	if ("requestLineUpClearance".equals(request)) {
		return "lineUpClearance";
	}

	return "takeOffClearance";
}

private boolean isEmpty(String value) {
	return value == null || value.length() == 0;
}

private void processEnactRouteRequest(Set<Message> messages) {
	if (isNone(requesting_enact_route)) {
		return;
	}

	Predicate response = new Predicate("enactRoute");
	response.addTerm(requesting_enact_route.getTerm(0));
	response.addTerm(requesting_enact_route.getTerm(1));

	addMessage(messages, response);
	requesting_enact_route = none_pred;
}

private void processEnactApproachRequest(Set<Message> messages) {
	if (isNone(requesting_enact_approach)) {
		return;
	}

	Predicate response = new Predicate("enactAppr");
	response.addTerm(
			new Literal(requesting_enact_approach.getTerm(0).toString()));

	addMessage(messages, response);
	requesting_enact_approach = none_pred;
}

private void processFlightPhaseUpdate(Set<Message> messages) {
	if (isNone(updating_flight_phase)) {
		return;
	}

	String phase = updating_flight_phase.getTerm(0).getFunctor();

	if (!isSupportedFlightPhase(phase)) {
		updating_flight_phase = none_pred;
		return;
	}

	if (!random_bool_generator.nextBoolean()) {
		return;
	}

	updateVehicleStatus(phase);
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
		return;
	}

	if ("lineup".equals(phase)) {
		setVehicleStatus("linedup");
		return;
	}

	setVehicleStatus("cruise");
}

private boolean isNone(Predicate value) {
	return value == null || "none".equals(value.getFunctor());
}

private Predicate predicate(String functor, String... terms) {
	Predicate result = new Predicate(functor);

	for (String term : terms) {
		result.addTerm(new Literal(term));
	}

	return result;
}

private void addMessage(Set<Message> messages, Predicate content) {
	messages.add(new Message(1, "env", "exec", content));
}