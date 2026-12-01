public Set<Message> generate_messages() {
    Set<Message> messages = drainPendingMessages();

    processVehicleProgress(messages);
    detectAndAvoidSensor(messages);

    requesting_flight_phase = respondImmediately(
        requesting_flight_phase,
        messages,
        createPredicate("veh", "status", vehicleStatus),
        "Flight Phase Returned"
    );
    requesting_fuel = respondImmediately(
        requesting_fuel,
        messages,
        createPredicate("fuel", "level", "200"),
        "Fuel Returned"
    );
    requesting_position = respondImmediately(
        requesting_position,
        messages,
        createPredicate("position", "52", "0", "1"),
        "Position Returned"
    );

    processAtcRequest(messages);

    requesting_taxi_route = respondRandomly(
        requesting_taxi_route,
        messages,
        createPredicate("route", "taxi", "0", "5", "1", "90")
    );
    requesting_route = respondRandomly(
        requesting_route,
        messages,
        createPredicate("route", "cruise", "0", "200", "100", "80")
    );
    requesting_emergency_avoid = respondRandomly(
        requesting_emergency_avoid,
        messages,
        createPredicate("enacting", "emergencyAvoid")
    );

    processEnactRouteRequest(messages);

    requesting_approach = respondRandomly(
        requesting_approach,
        messages,
        createPredicate("appr", "0", "240", "100", "80")
    );

    processEnactApproachRequest(messages);
    processFlightPhaseUpdate(messages);

    AJPFLogger.info(logname, toString());
    return messages;
}

private Set<Message> drainPendingMessages() {
    Set<Message> messages = new HashSet<Message>();

    for (Message message : exec_pending_messages) {
        messages.add(message);
        AJPFLogger.fine(logname, "Sent Message: " + message);
    }

    exec_pending_messages.clear();
    return messages;
}

private void processVehicleProgress(Set<Message> messages) {
    String event = pendingVehicleProgressEvent();

    if (event == null) {
        return;
    }

    boolean completed = random_bool_generator.nextBoolean();
    AJPFLogger.info(
        logname,
        "At Sumburgh or Landed " + (completed ? "True" : "False")
    );

    if (!completed) {
        return;
    }

    applyVehicleProgress(event);
    addMessage(messages, createPredicate("veh", event, "sumburgh"));
}

private String pendingVehicleProgressEvent() {
    if ("cruise".equals(vehicleStatus)) {
        return at_sumburgh ? null : "location";
    }

    if ("approach".equals(vehicleStatus)) {
        return landed ? null : "landed";
    }

    return null;
}

private void applyVehicleProgress(String event) {
    if ("location".equals(event)) {
        at_sumburgh = true;
        return;
    }

    landed = true;
}

private boolean respondImmediately(
    boolean pending,
    Set<Message> messages,
    Predicate response,
    String logMessage
) {
    if (pending) {
        AJPFLogger.info(logname, logMessage);
        addMessage(messages, response);
    }

    return false;
}

private boolean respondRandomly(
    boolean pending,
    Set<Message> messages,
    Predicate response
) {
    if (!pending) {
        return false;
    }

    if (!random_bool_generator.nextBoolean()) {
        return true;
    }

    addMessage(messages, response);
    return false;
}

private void processAtcRequest(Set<Message> messages) {
    if (atc.isEmpty()) {
        return;
    }

    if (!random_bool_generator.nextBoolean()) {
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
    int requestType = atcRequestType(request);
    String[][] responses = {
        {"taxiClearanceDenied", "taxiClearanceGiven"},
        {"lineUpClearanceDenied", "lineUpClearanceGiven"},
        {"takeOffClearanceDenied", "takeOffClearanceGiven"}
    };

    Predicate response = new Literal(responses[requestType][clearanceGiven ? 1 : 0]);

    if (requestType == 0 && clearanceGiven) {
        response.addTerm(new Literal("rwy090"));
    }

    return response;
}

private int atcRequestType(String request) {
    String[] requests = {
        "requestTaxiClearance",
        "requestLineUpClearance"
    };

    for (int index = 0; index < requests.length; index++) {
        if (requests[index].equals(request)) {
            return index;
        }
    }

    return 2;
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

    Predicate response = createPredicate(
        "enactAppr",
        requesting_enact_approach.getTerm(0).toString()
    );

    addMessage(messages, response);
    requesting_enact_approach = none_pred;
}

private void processFlightPhaseUpdate(Set<Message> messages) {
    if (isNone(updating_flight_phase)) {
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
    addMessage(messages, createPredicate("veh", "status", vehicleStatus));
    updating_flight_phase = none_pred;
}

private String statusForPhase(String phase) {
    String[] phases = {"taxying", "lineup", "takeOff"};
    String[] statuses = {
        at_sumburgh ? "waitingAtRamp" : "holding",
        "linedup",
        "cruise"
    };

    for (int index = 0; index < phases.length; index++) {
        if (phases[index].equals(phase)) {
            return statuses[index];
        }
    }

    return null;
}

private boolean isNone(Predicate predicate) {
    return "none".equals(predicate.getFunctor());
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