public Set<Message> generate_messages() {
    Set<Message> messages = collectPendingMessages();

    processVehicleProgress(messages);
    detectAndAvoidSensor(messages);

    processFlightPhaseRequest(messages);
    processFuelRequest(messages);
    processPositionRequest(messages);
    processAtcRequest(messages);
    processTaxiRouteRequest(messages);
    processRouteRequest(messages);
    processEmergencyAvoidRequest(messages);
    processEnactRouteRequest(messages);
    processApproachRequest(messages);
    processEnactApproachRequest(messages);
    processFlightPhaseUpdate(messages);

    AJPFLogger.info(logname, toString());
    return messages;
}

private Set<Message> collectPendingMessages() {
    Set<Message> messages = new HashSet<Message>();

    for (Message message : exec_pending_messages) {
        messages.add(message);
        AJPFLogger.fine(logname, "Sent Message: " + message);
    }

    exec_pending_messages.clear();
    return messages;
}

private void processVehicleProgress(Set<Message> messages) {
    boolean cruisingToSumburgh = "cruise".equals(vehicleStatus) && !at_sumburgh;
    boolean approachingToLand = "approach".equals(vehicleStatus) && !landed;

    if (!cruisingToSumburgh && !approachingToLand) {
        return;
    }

    boolean reachedDestination = random_bool_generator.nextBoolean();
    AJPFLogger.info(
        logname,
        reachedDestination
            ? "At Sumburgh or Landed True"
            : "At Sumburgh or Landed False"
    );

    if (!reachedDestination) {
        return;
    }

    if (cruisingToSumburgh) {
        at_sumburgh = true;
        addMessage(messages, predicate("veh", literal("location"), literal("sumburgh")));
    } else {
        landed = true;
        addMessage(messages, predicate("veh", literal("landed"), literal("sumburgh")));
    }
}

private void processFlightPhaseRequest(Set<Message> messages) {
    if (!requesting_flight_phase) {
        return;
    }

    AJPFLogger.info(logname, "Flight Phase Returned");
    addMessage(
        messages,
        predicate("veh", literal("status"), literal(vehicleStatus))
    );
    requesting_flight_phase = false;
}

private void processFuelRequest(Set<Message> messages) {
    if (!requesting_fuel) {
        return;
    }

    AJPFLogger.info(logname, "Fuel Returned");
    addMessage(messages, predicate("fuel", literal("level"), literal("200")));
    requesting_fuel = false;
}

private void processPositionRequest(Set<Message> messages) {
    if (!requesting_position) {
        return;
    }

    AJPFLogger.info(logname, "Position Returned");
    addMessage(
        messages,
        predicate("position", literal("52"), literal("0"), literal("1"))
    );
    requesting_position = false;
}

private void processAtcRequest(Set<Message> messages) {
    if (atc == null || atc.isEmpty() || !random_bool_generator.nextBoolean()) {
        return;
    }

    AJPFLogger.info(logname, "ATC Replies");

    boolean clearanceGiven = random_bool_generator.nextBoolean();
    Predicate response = new Predicate("atc");
    response.addTerm(createAtcResponse(atc, clearanceGiven));

    addMessage(messages, response);
    atc = "";
}

private Predicate createAtcResponse(String request, boolean clearanceGiven) {
    if ("requestTaxiClearance".equals(request)) {
        if (clearanceGiven) {
            Predicate clearance = new Literal("taxiClearanceGiven");
            clearance.addTerm(literal("rwy090"));
            return clearance;
        }
        return literal("taxiClearanceDenied");
    }

    if ("requestLineUpClearance".equals(request)) {
        return literal(
            clearanceGiven
                ? "lineUpClearanceGiven"
                : "lineUpClearanceDenied"
        );
    }

    return literal(
        clearanceGiven
            ? "takeOffClearanceGiven"
            : "takeOffClearanceDenied"
    );
}

private void processTaxiRouteRequest(Set<Message> messages) {
    if (!requesting_taxi_route || !random_bool_generator.nextBoolean()) {
        return;
    }

    addMessage(
        messages,
        predicate(
            "route",
            literal("taxi"),
            literal("0"),
            literal("5"),
            literal("1"),
            literal("90")
        )
    );
    requesting_taxi_route = false;
}

private void processRouteRequest(Set<Message> messages) {
    if (!requesting_route || !random_bool_generator.nextBoolean()) {
        return;
    }

    addMessage(
        messages,
        predicate(
            "route",
            literal("cruise"),
            literal("0"),
            literal("200"),
            literal("100"),
            literal("80")
        )
    );
    requesting_route = false;
}

private void processEmergencyAvoidRequest(Set<Message> messages) {
    if (!requesting_emergency_avoid || !random_bool_generator.nextBoolean()) {
        return;
    }

    addMessage(messages, predicate("enacting", literal("emergencyAvoid")));
    requesting_emergency_avoid = false;
}

private void processEnactRouteRequest(Set<Message> messages) {
    if (isNone(requesting_enact_route)) {
        return;
    }

    addMessage(
        messages,
        predicate(
            "enactRoute",
            requesting_enact_route.getTerm(0),
            requesting_enact_route.getTerm(1)
        )
    );
    requesting_enact_route = none_pred;
}

private void processApproachRequest(Set<Message> messages) {
    if (!requesting_approach || !random_bool_generator.nextBoolean()) {
        return;
    }

    addMessage(
        messages,
        predicate(
            "appr",
            literal("0"),
            literal("240"),
            literal("100"),
            literal("80")
        )
    );
    requesting_approach = false;
}

private void processEnactApproachRequest(Set<Message> messages) {
    if (isNone(requesting_enact_approach)) {
        return;
    }

    addMessage(
        messages,
        predicate(
            "enactAppr",
            literal(requesting_enact_approach.getTerm(0).toString())
        )
    );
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
    addMessage(
        messages,
        predicate("veh", literal("status"), literal(vehicleStatus))
    );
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

private boolean isNone(Predicate request) {
    return request == null || "none".equals(request.getFunctor());
}

private Predicate predicate(String functor, Term... terms) {
    Predicate predicate = new Predicate(functor);
    for (Term term : terms) {
        predicate.addTerm(term);
    }
    return predicate;
}

private Literal literal(String functor) {
    return new Literal(functor);
}

private void addMessage(Set<Message> messages, Predicate content) {
    messages.add(new Message(1, "env", "exec", content));
}