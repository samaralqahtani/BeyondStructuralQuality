public Set<Message> generate_messages() {
	Set<Message> messages = new HashSet<>();

	flushPendingMessages(messages);
	processArrival(messages);
	detectAndAvoidSensor(messages);

	respondWhenRequested(requesting_flight_phase, () -> {
		AJPFLogger.info(logname, "Flight Phase Returned");
		addEnvironmentMessage(
			messages,
			createPredicate("veh", "status", vehicleStatus)
		);
		requesting_flight_phase = false;
	});

	respondWhenRequested(requesting_fuel, () -> {
		AJPFLogger.info(logname, "Fuel Returned");
		addEnvironmentMessage(
			messages,
			createPredicate("fuel", "level", "200")
		);
		requesting_fuel = false;
	});

	respondWhenRequested(requesting_position, () -> {
		AJPFLogger.info(logname, "Position Returned");
		addEnvironmentMessage(
			messages,
			createPredicate("position", "52", "0", "1")
		);
		requesting_position = false;
	});

	processAtcRequest(messages);

	respondRandomly(requesting_taxi_route, () -> {
		addEnvironmentMessage(
			messages,
			createPredicate("route", "taxi", "0", "5", "1", "90")
		);
		requesting_taxi_route = false;
	});

	respondRandomly(requesting_route, () -> {
		addEnvironmentMessage(
			messages,
			createPredicate("route", "cruise", "0", "200", "100", "80")
		);
		requesting_route = false;
	});

	respondRandomly(requesting_emergency_avoid, () -> {
		addEnvironmentMessage(
			messages,
			createPredicate("enacting", "emergencyAvoid")
		);
		requesting_emergency_avoid = false;
	});

	processEnactRouteRequest(messages);

	respondRandomly(requesting_approach, () -> {
		addEnvironmentMessage(
			messages,
			createPredicate("appr", "0", "240", "100", "80")
		);
		requesting_approach = false;
	});

	processEnactApproachRequest(messages);
	processFlightPhaseUpdate(messages);

	AJPFLogger.info(logname, toString());
	return messages;
}

private void flushPendingMessages(Set<Message> messages) {
	exec_pending_messages.forEach(message -> {
		messages.add(message);
		AJPFLogger.fine(logname, "Sent Message: " + message);
	});
	exec_pending_messages.clear();
}

private void processArrival(Set<Message> messages) {
	boolean arriving = "cruise".equals(vehicleStatus) & !at_sumburgh;
	boolean landing = "approach".equals(vehicleStatus) & !landed;

	runIf(arriving | landing, () -> {
		boolean completed = random_bool_generator.nextBoolean();
		String outcome = new String[] {"False", "True"}[
			Boolean.compare(completed, false)
		];
		AJPFLogger.info(logname, "At Sumburgh or Landed " + outcome);

		runIf(completed & arriving, () -> {
			at_sumburgh = true;
			addEnvironmentMessage(
				messages,
				createPredicate("veh", "location", "sumburgh")
			);
		});

		runIf(completed & landing, () -> {
			landed = true;
			addEnvironmentMessage(
				messages,
				createPredicate("veh", "landed", "sumburgh")
			);
		});
	});
}

private void respondWhenRequested(boolean requested, Runnable response) {
	runIf(requested, response);
}

private void respondRandomly(boolean requested, Runnable response) {
	runIf(requested, () ->
		runIf(random_bool_generator.nextBoolean(), response)
	);
}

private void processAtcRequest(Set<Message> messages) {
	runIf(!atc.isEmpty(), () ->
		runIf(random_bool_generator.nextBoolean(), () -> {
			AJPFLogger.info(logname, "ATC Replies");

			boolean granted = random_bool_generator.nextBoolean();
			Predicate response = new Predicate("atc");
			response.addTerm(createAtcClearance(atc, granted));

			addEnvironmentMessage(messages, response);
			atc = "";
		})
	);
}

private Predicate createAtcClearance(String request, boolean granted) {
	String clearance;

	switch (request) {
		case "requestTaxiClearance":
			clearance = "taxiClearance";
			break;
		case "requestLineUpClearance":
			clearance = "lineUpClearance";
			break;
		default:
			clearance = "takeOffClearance";
			break;
	}

	String result = new String[] {"Denied", "Given"}[
		Boolean.compare(granted, false)
	];
	Predicate response = new Literal(clearance + result);

	runIf(granted & "requestTaxiClearance".equals(request), () ->
		response.addTerm(new Literal("rwy090"))
	);

	return response;
}

private void processEnactRouteRequest(Set<Message> messages) {
	runIf(isPending(requesting_enact_route), () -> {
		Predicate response = new Predicate("enactRoute");
		response.addTerm(requesting_enact_route.getTerm(0));
		response.addTerm(requesting_enact_route.getTerm(1));

		addEnvironmentMessage(messages, response);
		requesting_enact_route = none_pred;
	});
}

private void processEnactApproachRequest(Set<Message> messages) {
	runIf(isPending(requesting_enact_approach), () -> {
		Predicate response = new Predicate("enactAppr");
		response.addTerm(
			new Literal(requesting_enact_approach.getTerm(0).toString())
		);

		addEnvironmentMessage(messages, response);
		requesting_enact_approach = none_pred;
	});
}

private void processFlightPhaseUpdate(Set<Message> messages) {
	runIf(updating_flight_phase != none_pred, () -> {
		String phase = updating_flight_phase.getTerm(0).getFunctor();
		boolean supported = isSupportedFlightPhase(phase);

		runIf(supported, () ->
			runIf(random_bool_generator.nextBoolean(), () -> {
				setVehicleStatus(nextStatusForPhase(phase));
				addEnvironmentMessage(
					messages,
					createPredicate("veh", "status", vehicleStatus)
				);
				updating_flight_phase = none_pred;
			})
		);

		runIf(!supported, () -> updating_flight_phase = none_pred);
	});
}

private boolean isSupportedFlightPhase(String phase) {
	return "taxying".equals(phase)
		| "lineup".equals(phase)
		| "takeOff".equals(phase);
}

private String nextStatusForPhase(String phase) {
	switch (phase) {
		case "taxying":
			return new String[] {"holding", "waitingAtRamp"}[
				Boolean.compare(at_sumburgh, false)
			];
		case "lineup":
			return "linedup";
		case "takeOff":
			return "cruise";
		default:
			throw new IllegalArgumentException(
				"Unsupported flight phase: " + phase
			);
	}
}

private boolean isPending(Predicate request) {
	return request != null && !"none".equals(request.getFunctor());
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

private void runIf(boolean condition, Runnable action) {
	if (condition) {
		action.run();
	}
}