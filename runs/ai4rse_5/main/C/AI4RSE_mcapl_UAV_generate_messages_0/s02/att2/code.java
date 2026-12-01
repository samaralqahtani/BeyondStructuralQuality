public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();

    drainPendingMessages(messages);
    generateArrivalMessage(messages);
    detectAndAvoidSensor(messages);

    requesting_flight_phase = sendRequestedMessage(
        requesting_flight_phase,
        messages,
        "Flight Phase Returned",
        "veh",
        "status",
        vehicleStatus
    );
    requesting_fuel = sendRequestedMessage(
        requesting_fuel,
        messages,
        "Fuel Returned",
        "fuel",
        "level",
        "200"
    );
    requesting_position = sendRequestedMessage(
        requesting_position,
        messages,
        "Position Returned",
        "position",
        "52",
        "0",
        "1"
    );

    generateAtcMessage(messages);

    requesting_taxi_route = sendRandomMessage(
        requesting_taxi_route,
        messages,
        "route",
        "taxi",
        "0",
        "5",
        "1",
        "90"
    );
    requesting_route = sendRandomMessage(
        requesting_route,
        messages,
        "route",
        "cruise",
        "0",
        "200",
        "100",
        "80"
    );
    requesting_emergency_avoid = sendRandomMessage(
        requesting_emergency_avoid,
        messages,
        "enacting",
        "emergencyAvoid"
    );

    generateEnactRouteMessage(messages);

    requesting_approach = sendRandomMessage(
        requesting_approach,
        messages,
        "appr",
        "0",
        "240",
        "100",
        "80"
    );

    generateEnactApproachMessage(messages);
    generateFlightPhaseUpdate(messages);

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

private void generateArrivalMessage(Set<Message> messages) {
    String arrivalEvent = pendingArrivalEvent();
    if (arrivalEvent == null) {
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

    if ("location".equals(arrivalEvent)) {
        at_sumburgh = true;
    } else {
        landed = true;
    }

    messages.add(createMessage("veh", arrivalEvent, "sumburgh"));
}

private String pendingArrivalEvent() {
    if ("cruise".equals(vehicleStatus)) {
        return at_sumburgh ? null : "location";
    }
    if ("approach".equals(vehicleStatus)) {
        return landed ? null : "landed";
    }
    return null;
}

private boolean sendRequestedMessage(
    boolean requested,
    Set<Message> messages,
    String logMessage,
    String functor,
    String... terms
) {
    if (!requested) {
        return false;
    }

    AJPFLogger.info(logname, logMessage);
    messages.add(createMessage(functor, terms));
    return false;
}

private boolean sendRandomMessage(
    boolean requested,
    Set<Message> messages,
    String functor,
    String... terms
) {
    if (!requested) {
        return false;
    }
    if (!random_bool_generator.nextBoolean()) {
        return true;
    }

    messages.add(createMessage(functor, terms));
    return false;
}

private void generateAtcMessage(Set<Message> messages) {
    if (atc.isEmpty()) {
        return;
    }
    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    AJPFLogger.info(logname, "ATC Replies");

    boolean granted = random_bool_generator.nextBoolean();
    messages.add(createMessage(createAtcResponse(atc, granted)));
    atc = "";
}

private Predicate createAtcResponse(String request, boolean granted) {
    String clearanceType = clearanceType(request);
    String outcome = granted ? "Given" : "Denied";

    Predicate response = new Predicate("atc");
    Predicate clearance = new Literal(clearanceType + "Clearance" + outcome);

    if (granted && "taxi".equals(clearanceType)) {
        clearance.addTerm(new Literal("rwy090"));
    }

    response.addTerm(clearance);
    return response;
}

private String clearanceType(String request) {
    if ("requestTaxiClearance".equals(request)) {
        return "taxi";
    }
    if ("requestLineUpClearance".equals(request)) {
        return "lineUp";
    }
    return "takeOff";
}

private void generateEnactRouteMessage(Set<Message> messages) {
    if ("none".equals(requesting_enact_route.getFunctor())) {
        return;
    }

    Predicate response = new Predicate("enactRoute");
    response.addTerm(requesting_enact_route.getTerm(0));
    response.addTerm(requesting_enact_route.getTerm(1));
    messages.add(createMessage(response));

    requesting_enact_route = none_pred;
}

private void generateEnactApproachMessage(Set<Message> messages) {
    if ("none".equals(requesting_enact_approach.getFunctor())) {
        return;
    }

    messages.add(createMessage(
        "enactAppr",
        requesting_enact_approach.getTerm(0).toString()
    ));
    requesting_enact_approach = none_pred;
}

private void generateFlightPhaseUpdate(Set<Message> messages) {
    if (updating_flight_phase == none_pred) {
        return;
    }

    String phase = updating_flight_phase.getTerm(0).getFunctor();
    String newStatus = statusForPhase(phase);

    if (newStatus == null) {
        updating_flight_phase = none_pred;
        return;
    }
    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    setVehicleStatus(newStatus);
    messages.add(createMessage("veh", "status", vehicleStatus));
    updating_flight_phase = none_pred;
}

private String statusForPhase(String phase) {
    if ("taxying".equals(phase)) {
        return at_sumburgh ? "waitingAtRamp" : "holding";
    }
    if ("lineup".equals(phase)) {
        return "linedup";
    }
    if ("takeOff".equals(phase)) {
        return "cruise";
    }
    return null;
}

private Message createMessage(String functor, String... terms) {
    Predicate predicate = new Predicate(functor);
    for (String term : terms) {
        predicate.addTerm(new Literal(term));
    }
    return createMessage(predicate);
}

private Message createMessage(Predicate predicate) {
    return new Message(1, "env", "exec", predicate);
}