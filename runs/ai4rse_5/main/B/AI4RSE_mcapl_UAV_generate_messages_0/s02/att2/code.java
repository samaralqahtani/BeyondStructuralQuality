public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();

    sendPendingMessages(messages);
    processArrival(messages);
    detectAndAvoidSensor(messages);

    requesting_flight_phase = completeRequest(
        requesting_flight_phase,
        messages,
        "Flight Phase Returned",
        "veh",
        "status",
        vehicleStatus
    );
    requesting_fuel = completeRequest(
        requesting_fuel,
        messages,
        "Fuel Returned",
        "fuel",
        "level",
        "200"
    );
    requesting_position = completeRequest(
        requesting_position,
        messages,
        "Position Returned",
        "position",
        "52",
        "0",
        "1"
    );

    processAtcRequest(messages);

    requesting_taxi_route = completeRandomRequest(
        requesting_taxi_route,
        messages,
        "route",
        "taxi",
        "0",
        "5",
        "1",
        "90"
    );
    requesting_route = completeRandomRequest(
        requesting_route,
        messages,
        "route",
        "cruise",
        "0",
        "200",
        "100",
        "80"
    );
    requesting_emergency_avoid = completeRandomRequest(
        requesting_emergency_avoid,
        messages,
        "enacting",
        "emergencyAvoid"
    );

    processEnactRouteRequest(messages);

    requesting_approach = completeRandomRequest(
        requesting_approach,
        messages,
        "appr",
        "0",
        "240",
        "100",
        "80"
    );

    processEnactApproachRequest(messages);
    processFlightPhaseUpdate(messages);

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

private void processArrival(Set<Message> messages) {
    Predicate arrival = pendingArrival();
    if (arrival == null) {
        return;
    }

    boolean arrived = random_bool_generator.nextBoolean();
    AJPFLogger.info(
        logname,
        arrived ? "At Sumburgh or Landed True" : "At Sumburgh or Landed False"
    );

    if (arrived) {
        applyArrival();
        addMessage(messages, arrival);
    }
}

private Predicate pendingArrival() {
    if ("cruise".equals(vehicleStatus) && !at_sumburgh) {
        return predicate("veh", "location", "sumburgh");
    }
    if ("approach".equals(vehicleStatus) && !landed) {
        return predicate("veh", "landed", "sumburgh");
    }
    return null;
}

private void applyArrival() {
    if ("cruise".equals(vehicleStatus)) {
        at_sumburgh = true;
    } else {
        landed = true;
    }
}

private boolean completeRequest(
        boolean requested,
        Set<Message> messages,
        String logMessage,
        String functor,
        String... terms) {
    if (requested) {
        AJPFLogger.info(logname, logMessage);
        addMessage(messages, predicate(functor, terms));
    }
    return false;
}

private boolean completeRandomRequest(
        boolean requested,
        Set<Message> messages,
        String functor,
        String... terms) {
    if (!requested) {
        return false;
    }
    if (!random_bool_generator.nextBoolean()) {
        return true;
    }

    addMessage(messages, predicate(functor, terms));
    return false;
}

private void processAtcRequest(Set<Message> messages) {
    if (atc.isEmpty() || !random_bool_generator.nextBoolean()) {
        return;
    }

    AJPFLogger.info(logname, "ATC Replies");
    boolean granted = random_bool_generator.nextBoolean();

    Predicate response = new Predicate("atc");
    response.addTerm(createAtcResponse(atc, granted));
    addMessage(messages, response);

    atc = "";
}

private Predicate createAtcResponse(String request, boolean granted) {
    switch (request) {
        case "requestTaxiClearance":
            return createTaxiClearanceResponse(granted);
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

private Predicate createTaxiClearanceResponse(boolean granted) {
    Predicate response = new Literal(
        granted ? "taxiClearanceGiven" : "taxiClearanceDenied"
    );
    if (granted) {
        response.addTerm(new Literal("rwy090"));
    }
    return response;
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
        new Literal(requesting_enact_approach.getTerm(0).toString())
    );
    addMessage(messages, response);

    requesting_enact_approach = none_pred;
}

private boolean isNone(Predicate request) {
    return request == null || "none".equals(request.getFunctor());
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
    addMessage(messages, predicate("veh", "status", vehicleStatus));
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