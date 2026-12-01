public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();

    drainPendingMessages(messages);
    reportArrival(messages);
    detectAndAvoidSensor(messages);

    requesting_flight_phase = completeRequest(
        requesting_flight_phase,
        messages,
        "Flight Phase Returned",
        predicate("veh", "status", vehicleStatus)
    );
    requesting_fuel = completeRequest(
        requesting_fuel,
        messages,
        "Fuel Returned",
        predicate("fuel", "level", "200")
    );
    requesting_position = completeRequest(
        requesting_position,
        messages,
        "Position Returned",
        predicate("position", "52", "0", "1")
    );

    processAtcRequest(messages);

    requesting_taxi_route = completeRandomRequest(
        requesting_taxi_route,
        messages,
        predicate("route", "taxi", "0", "5", "1", "90")
    );
    requesting_route = completeRandomRequest(
        requesting_route,
        messages,
        predicate("route", "cruise", "0", "200", "100", "80")
    );
    requesting_emergency_avoid = completeRandomRequest(
        requesting_emergency_avoid,
        messages,
        predicate("enacting", "emergencyAvoid")
    );

    enactRequestedRoute(messages);

    requesting_approach = completeRandomRequest(
        requesting_approach,
        messages,
        predicate("appr", "0", "240", "100", "80")
    );

    enactRequestedApproach(messages);
    processFlightPhaseUpdate(messages);

    AJPFLogger.info(logname, toString());
    return messages;
}

private void drainPendingMessages(Set<Message> messages) {
    for (Message message : exec_pending_messages) {
        messages.add(message);
        AJPFLogger.fine(logname, "Sent Message: " + message);
    }
    exec_pending_messages.clear();
}

private void reportArrival(Set<Message> messages) {
    boolean arrivingAtSumburgh = "cruise".equals(vehicleStatus) && !at_sumburgh;
    boolean landing = "approach".equals(vehicleStatus) && !landed;

    if (!(arrivingAtSumburgh || landing)) {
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
        addMessage(messages, predicate("veh", "location", "sumburgh"));
        return;
    }

    landed = true;
    addMessage(messages, predicate("veh", "landed", "sumburgh"));
}

private boolean completeRequest(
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

private boolean completeRandomRequest(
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

private void processAtcRequest(Set<Message> messages) {
    if (atc == null || atc.isEmpty()) {
        return;
    }

    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    AJPFLogger.info(logname, "ATC Replies");

    Predicate response = new Predicate("atc");
    response.addTerm(createAtcResponse(
        atc,
        random_bool_generator.nextBoolean()
    ));

    addMessage(messages, response);
    atc = "";
}

private Predicate createAtcResponse(String request, boolean granted) {
    switch (request) {
        case "requestTaxiClearance":
            return createTaxiClearanceResponse(granted);
        case "requestLineUpClearance":
            return new Literal(
                granted
                    ? "lineUpClearanceGiven"
                    : "lineUpClearanceDenied"
            );
        default:
            return new Literal(
                granted
                    ? "takeOffClearanceGiven"
                    : "takeOffClearanceDenied"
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

private void enactRequestedRoute(Set<Message> messages) {
    if (!isPending(requesting_enact_route)) {
        return;
    }

    Predicate response = new Predicate("enactRoute");
    response.addTerm(requesting_enact_route.getTerm(0));
    response.addTerm(requesting_enact_route.getTerm(1));
    addMessage(messages, response);

    requesting_enact_route = none_pred;
}

private void enactRequestedApproach(Set<Message> messages) {
    if (!isPending(requesting_enact_approach)) {
        return;
    }

    Predicate response = new Predicate("enactAppr");
    response.addTerm(new Literal(
        requesting_enact_approach.getTerm(0).toString()
    ));
    addMessage(messages, response);

    requesting_enact_approach = none_pred;
}

private void processFlightPhaseUpdate(Set<Message> messages) {
    if (!isPending(updating_flight_phase)) {
        return;
    }

    String phase = updating_flight_phase.getTerm(0).getFunctor();
    if (!isDeparturePhase(phase)) {
        updating_flight_phase = none_pred;
        return;
    }

    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    applyFlightPhase(phase);
    addMessage(messages, predicate("veh", "status", vehicleStatus));
    updating_flight_phase = none_pred;
}

private boolean isDeparturePhase(String phase) {
    return "taxying".equals(phase)
        || "lineup".equals(phase)
        || "takeOff".equals(phase);
}

private void applyFlightPhase(String phase) {
    switch (phase) {
        case "taxying":
            setVehicleStatus(at_sumburgh ? "waitingAtRamp" : "holding");
            break;
        case "lineup":
            setVehicleStatus("linedup");
            break;
        case "takeOff":
            setVehicleStatus("cruise");
            break;
        default:
            break;
    }
}

private boolean isPending(Predicate request) {
    return request != null && !"none".equals(request.getFunctor());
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