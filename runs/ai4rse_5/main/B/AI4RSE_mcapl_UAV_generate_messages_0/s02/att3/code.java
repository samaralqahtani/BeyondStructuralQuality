public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();

    sendPendingMessages(messages);
    processArrival(messages);
    detectAndAvoidSensor(messages);

    requesting_flight_phase = sendImmediateResponse(
            requesting_flight_phase,
            messages,
            "Flight Phase Returned",
            "veh",
            "status",
            vehicleStatus);

    requesting_fuel = sendImmediateResponse(
            requesting_fuel,
            messages,
            "Fuel Returned",
            "fuel",
            "level",
            "200");

    requesting_position = sendImmediateResponse(
            requesting_position,
            messages,
            "Position Returned",
            "position",
            "52",
            "0",
            "1");

    processAtcResponse(messages);

    requesting_taxi_route = sendRandomResponse(
            requesting_taxi_route,
            messages,
            "route",
            "taxi",
            "0",
            "5",
            "1",
            "90");

    requesting_route = sendRandomResponse(
            requesting_route,
            messages,
            "route",
            "cruise",
            "0",
            "200",
            "100",
            "80");

    requesting_emergency_avoid = sendRandomResponse(
            requesting_emergency_avoid,
            messages,
            "enacting",
            "emergencyAvoid");

    processEnactRoute(messages);

    requesting_approach = sendRandomResponse(
            requesting_approach,
            messages,
            "appr",
            "0",
            "240",
            "100",
            "80");

    processEnactApproach(messages);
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
    String arrivalEvent = getPendingArrivalEvent();
    if (arrivalEvent == null) {
        return;
    }

    boolean arrived = random_bool_generator.nextBoolean();
    AJPFLogger.info(
            logname,
            "At Sumburgh or Landed " + (arrived ? "True" : "False"));

    if (!arrived) {
        return;
    }

    if ("location".equals(arrivalEvent)) {
        at_sumburgh = true;
    } else {
        landed = true;
    }

    addMessage(messages, createPredicate("veh", arrivalEvent, "sumburgh"));
}

private String getPendingArrivalEvent() {
    if ("cruise".equals(vehicleStatus)) {
        return at_sumburgh ? null : "location";
    }
    if ("approach".equals(vehicleStatus)) {
        return landed ? null : "landed";
    }
    return null;
}

private boolean sendImmediateResponse(
        boolean requested,
        Set<Message> messages,
        String logMessage,
        String functor,
        String... terms) {

    if (!requested) {
        return false;
    }

    AJPFLogger.info(logname, logMessage);
    addMessage(messages, createPredicate(functor, terms));
    return false;
}

private boolean sendRandomResponse(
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

    addMessage(messages, createPredicate(functor, terms));
    return false;
}

private void processAtcResponse(Set<Message> messages) {
    if (atc.isEmpty()) {
        return;
    }
    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    AJPFLogger.info(logname, "ATC Replies");

    boolean granted = random_bool_generator.nextBoolean();
    Predicate response = new Predicate("atc");
    response.addTerm(createAtcClearance(atc, granted));

    addMessage(messages, response);
    atc = "";
}

private Predicate createAtcClearance(String request, boolean granted) {
    String clearance;

    switch (request) {
        case "requestTaxiClearance":
            clearance = granted
                    ? "taxiClearanceGiven"
                    : "taxiClearanceDenied";
            break;
        case "requestLineUpClearance":
            clearance = granted
                    ? "lineUpClearanceGiven"
                    : "lineUpClearanceDenied";
            break;
        default:
            clearance = granted
                    ? "takeOffClearanceGiven"
                    : "takeOffClearanceDenied";
            break;
    }

    Predicate response = new Literal(clearance);
    if (granted && "requestTaxiClearance".equals(request)) {
        response.addTerm(new Literal("rwy090"));
    }
    return response;
}

private void processEnactRoute(Set<Message> messages) {
    if (isNone(requesting_enact_route)) {
        return;
    }

    Predicate response = new Predicate("enactRoute");
    response.addTerm(requesting_enact_route.getTerm(0));
    response.addTerm(requesting_enact_route.getTerm(1));
    addMessage(messages, response);

    requesting_enact_route = none_pred;
}

private void processEnactApproach(Set<Message> messages) {
    if (isNone(requesting_enact_approach)) {
        return;
    }

    Predicate response = new Predicate("enactAppr");
    response.addTerm(
            new Literal(requesting_enact_approach.getTerm(0).toString()));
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
    String nextStatus = getStatusForPhase(phase);

    if (nextStatus == null) {
        updating_flight_phase = none_pred;
        return;
    }
    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    setVehicleStatus(nextStatus);
    addMessage(
            messages,
            createPredicate("veh", "status", vehicleStatus));
    updating_flight_phase = none_pred;
}

private String getStatusForPhase(String phase) {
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

private Predicate createPredicate(String functor, String... terms) {
    Predicate predicate = new Predicate(functor);
    for (String term : terms) {
        predicate.addTerm(new Literal(term));
    }
    return predicate;
}

private void addMessage(Set<Message> messages, Predicate content) {
    messages.add(new Message(1, "env", "exec", content));
}